# Migrate users from PostgreSQL to Keycloak
# Run from: shopping/ directory

$REALM     = "Shopping"
$KC_URL    = "http://localhost:8180"
$KC_USER   = "admin"
$KC_PASS   = "admin"
$DB_CTR    = "shopping-postgres"
$DB_USER   = "shopping"
$DB_NAME   = "shopping"

# --- get admin token ---
$tokenResp = Invoke-RestMethod "$KC_URL/realms/master/protocol/openid-connect/token" `
    -Method Post `
    -Body @{ grant_type="password"; client_id="admin-cli"; username=$KC_USER; password=$KC_PASS }
$token   = $tokenResp.access_token
$headers = @{ Authorization = "Bearer $token"; "Content-Type" = "application/json" }

Write-Host "Got Keycloak admin token`n"

# --- read users from PostgreSQL ---
$raw = docker exec $DB_CTR psql -U $DB_USER -d $DB_NAME -t -A -F "|" `
    -c "SELECT u.id, u.username, u.email, u.password, COALESCE(r.name,'CUSTOMER') FROM users u LEFT JOIN roles r ON u.role_id = r.id WHERE u.delete_flag IS NOT TRUE AND u.keycloak_id IS NULL ORDER BY u.id"

$lines = $raw -split "`n" | Where-Object { $_.Trim() -ne "" }
Write-Host "Found $($lines.Count) user(s) to migrate`n"

foreach ($line in $lines) {
    $parts    = $line -split "\|"
    $dbId     = $parts[0].Trim()
    $username = $parts[1].Trim()
    $email    = $parts[2].Trim()
    $hash     = $parts[3].Trim()
    $roleName = $parts[4].Trim()

    # extract bcrypt rounds from hash ($2a$10$...)
    $rounds = ([regex]::Match($hash, '\$2[ab]\$(\d+)\$')).Groups[1].Value
    if (-not $rounds) { $rounds = "10" }

    # build credential JSON (credentialData and secretData must be JSON *strings*)
    $credData   = "{`"hashIterations`":$rounds,`"algorithm`":`"bcrypt`",`"additionalParameters`":{}}"
    $hashEsc    = $hash -replace '"', '\"'
    $secretData = "{`"value`":`"$hashEsc`",`"salt`":`"`",`"additionalParameters`":{}}"

    $userJson = @{
        username        = $username
        email           = $email
        enabled         = $true
        emailVerified   = $true
        requiredActions = @()          # empty — no VERIFY_PROFILE, no UPDATE_PASSWORD; migrated users log in with their existing password
        credentials     = @(
            @{
                type           = "password"
                temporary      = $false
                credentialData = $credData
                secretData     = $secretData
            }
        )
    } | ConvertTo-Json -Depth 5

    try {
        # create user
        $resp = Invoke-WebRequest "$KC_URL/admin/realms/$REALM/users" `
            -Method Post -Body $userJson -Headers $headers -UseBasicParsing -ErrorAction Stop
        $keycloakId = ($resp.Headers.Location -split "/")[-1]

        # assign realm role
        $role     = Invoke-RestMethod "$KC_URL/admin/realms/$REALM/roles/$roleName" -Headers @{Authorization="Bearer $token"}
        $roleJson = ConvertTo-Json @($role) -Depth 3
        Invoke-RestMethod "$KC_URL/admin/realms/$REALM/users/$keycloakId/role-mappings/realm" `
            -Method Post -Body $roleJson -Headers $headers | Out-Null

        # write keycloak_id back to DB
        docker exec $DB_CTR psql -U $DB_USER -d $DB_NAME -c `
            "UPDATE users SET keycloak_id = '$keycloakId' WHERE id = $dbId" | Out-Null

        Write-Host "OK  $username  ->  $keycloakId  (role: $roleName)"
    } catch {
        $msg = $_.Exception.Message
        Write-Host "ERR $username : $msg"
    }
}

Write-Host "`nDone."
