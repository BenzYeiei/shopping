<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8"/>
  <meta name="viewport" content="width=device-width, initial-scale=1"/>
  <meta name="robots" content="noindex, nofollow"/>
  <title>Update Password – Store Shop</title>
  <style>
    *, *::before, *::after { box-sizing: border-box; margin: 0; padding: 0; }
    body {
      font-family: ui-sans-serif, system-ui, -apple-system, sans-serif;
      background: #fff;
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 2.5rem 1.5rem;
      color: #111827;
    }
    .wrapper { width: 100%; max-width: 32rem; }
    .card {
      background: #fff;
      border: 1px solid #e5e7eb;
      border-radius: 1rem;
      box-shadow: 0 1px 2px 0 rgba(0,0,0,.05);
      padding: 2rem;
    }
    h1 { font-size: 1.25rem; font-weight: 700; color: #111827; margin-bottom: 0.25rem; }
    .subtitle { font-size: 0.875rem; color: #6b7280; margin-bottom: 1.75rem; }
    .alert { padding: .75rem 1rem; border-radius: .5rem; font-size: .875rem; margin-bottom: 1.25rem; }
    .alert-error   { background:#fef2f2; border:1px solid #fecaca; color:#dc2626; }
    .alert-warning { background:#fffbeb; border:1px solid #fde68a; color:#d97706; }
    .alert-success { background:#f0fdf4; border:1px solid #bbf7d0; color:#16a34a; }
    .alert-info    { background:#eff6ff; border:1px solid #bfdbfe; color:#2563eb; }
    .field + .field { margin-top: 1rem; }
    .field label {
      display: block; font-size: .875rem; font-weight: 500;
      color: #374151; margin-bottom: .375rem;
    }
    .field input {
      display: block; width: 100%;
      padding: .625rem .875rem;
      border: 1px solid #d1d5db; border-radius: .5rem;
      font-size: .875rem; color: #111827; background: #fff;
      outline: none; font-family: inherit;
      transition: border-color .15s, box-shadow .15s;
    }
    .field input:focus { border-color:#6366f1; box-shadow:0 0 0 2px rgba(99,102,241,.2); }
    .field input.input-error { border-color:#dc2626; }
    .field-error { font-size: .75rem; color: #dc2626; margin-top: .375rem; }
    .btn {
      display: block; width: 100%; padding: .625rem 1rem;
      background: #4f46e5; color: #fff; border: none; border-radius: .5rem;
      font-size: .875rem; font-weight: 500; cursor: pointer;
      transition: background .15s; font-family: inherit; margin-top: 1.5rem;
    }
    .btn:hover    { background: #4338ca; }
    .btn:disabled { opacity: .5; cursor: not-allowed; }
    .btn-cancel {
      display: block; width: 100%; padding: .625rem 1rem;
      background: #fff; color: #374151; border: 1px solid #d1d5db; border-radius: .5rem;
      font-size: .875rem; font-weight: 500; cursor: pointer;
      transition: background .15s; font-family: inherit; margin-top: .75rem;
      text-align: center; text-decoration: none;
    }
    .btn-cancel:hover { background: #f9fafb; }
  </style>
</head>
<body>
  <div class="wrapper">
    <div class="card">
      <h1>Store Shop</h1>
      <p class="subtitle">Set a new password for your account</p>

      <#if message?? && message?has_content>
        <div class="alert alert-${message.type!"info"}">${message.summary!""}</div>
      </#if>

      <form action="${url.loginAction}" method="post"
            onsubmit="document.getElementById('kc-passwd-update').disabled=true">

        <input type="hidden" id="id-hidden-input" name="credentialId"
               <#if auth?? && auth.selectedCredential?has_content>value="${auth.selectedCredential}"</#if>/>

        <div class="field">
          <label for="password-new">New password</label>
          <input id="password-new" name="password-new" type="password"
                 autocomplete="new-password" placeholder="New password"
                 class="${messagesPerField.existsError('password-new')?then('input-error', '')}"/>
          <#if messagesPerField.existsError('password-new')>
            <p class="field-error">${messagesPerField.get('password-new')}</p>
          </#if>
        </div>

        <div class="field">
          <label for="password-confirm">Confirm new password</label>
          <input id="password-confirm" name="password-confirm" type="password"
                 autocomplete="new-password" placeholder="Confirm new password"
                 class="${messagesPerField.existsError('password-confirm')?then('input-error', '')}"/>
          <#if messagesPerField.existsError('password-confirm')>
            <p class="field-error">${messagesPerField.get('password-confirm')}</p>
          </#if>
        </div>

        <button class="btn" type="submit" id="kc-passwd-update">Update Password</button>

        <#if isAppInitiatedAction??>
          <form action="${url.loginAction}" method="post" style="margin-top:.75rem">
            <button type="submit" name="cancel-aia" value="true" class="btn-cancel">Cancel</button>
          </form>
        </#if>
      </form>
    </div>
  </div>
</body>
</html>
