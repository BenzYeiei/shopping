package com.kritsanas.shopping.user.service;

import com.kritsanas.shopping.shared.config.KeycloakAdminProperties;
import com.kritsanas.shopping.user.dto.request.UserRequest;
import com.kritsanas.shopping.user.dto.response.UserResponse;
import com.kritsanas.shopping.user.jpa.UserRepository;
import com.kritsanas.shopping.model.user.User;
import com.kritsanas.shopping.shared.service.tool.CreateTool;
import com.kritsanas.shopping.shared.service.tool.DeleteTool;
import com.kritsanas.shopping.shared.service.tool.UpdateTool;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final CreateTool createTool;
    private final UpdateTool updateTool;
    private final DeleteTool deleteTool;
    private final KeycloakAdminProperties keycloakAdmin;
    private final RestClient restClient = RestClient.create();

    public UserResponse syncFromKeycloak(String keycloakId, String username, String email) {
        return userRepository.findByKeycloakId(keycloakId)
                .map(this::toResponse)
                .orElseGet(() -> {
                    User user = User.builder()
                            .keycloakId(keycloakId)
                            .username(username)
                            .email(email)
                            .activeFlag(true)
                            .createdDate(LocalDateTime.now())
                            .build();
                    return toResponse(userRepository.save(user));
                });
    }

    public List<UserResponse> readAll() {
        return userRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public UserResponse readOne(Long id) {
        return userRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new RuntimeException("User not found: " + id));
    }

    public void create(UserRequest request) {
        String adminToken = getAdminToken();
        String keycloakId = createKeycloakUser(adminToken, request);
        assignRole(adminToken, keycloakId, request.getRoleName());
    }

    public void update(Long id, UserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found: " + id));
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        updateTool.stamp(user);
        userRepository.save(user);
    }

    public void delete(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found: " + id));
        deleteTool.stamp(user);
        userRepository.save(user);
    }

    private String getAdminToken() {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "password");
        form.add("client_id", keycloakAdmin.getClientId());
        form.add("username", keycloakAdmin.getUsername());
        form.add("password", keycloakAdmin.getPassword());

        @SuppressWarnings("unchecked")
        var resp = restClient.post()
                .uri(keycloakAdmin.getUrl() + "/realms/master/protocol/openid-connect/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);

        return (String) resp.get("access_token");
    }

    private String createKeycloakUser(String token, UserRequest request) {
        var credential = Map.of(
                "type", "password",
                "value", request.getTemporaryPassword(),
                "temporary", true
        );
        var body = Map.of(
                "username", request.getUsername(),
                "email", request.getEmail(),
                "enabled", true,
                "emailVerified", true,
                "requiredActions", List.of("UPDATE_PASSWORD"),
                "credentials", List.of(credential)
        );

        var response = restClient.post()
                .uri(keycloakAdmin.getUrl() + "/admin/realms/" + keycloakAdmin.getRealm() + "/users")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();

        String location = response.getHeaders().getFirst("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }

    private void assignRole(String token, String keycloakId, String roleName) {
        if (roleName == null || roleName.isBlank()) return;

        @SuppressWarnings("unchecked")
        var role = restClient.get()
                .uri(keycloakAdmin.getUrl() + "/admin/realms/" + keycloakAdmin.getRealm() + "/roles/" + roleName)
                .header("Authorization", "Bearer " + token)
                .retrieve()
                .body(Map.class);

        restClient.post()
                .uri(keycloakAdmin.getUrl() + "/admin/realms/" + keycloakAdmin.getRealm() + "/users/" + keycloakId + "/role-mappings/realm")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(List.of(role))
                .retrieve()
                .toBodilessEntity();
    }

    private UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .keycloakId(user.getKeycloakId())
                .username(user.getUsername())
                .email(user.getEmail())
                .build();
    }
}
