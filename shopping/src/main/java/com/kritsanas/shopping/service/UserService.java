package com.kritsanas.shopping.service;

import com.kritsanas.shopping.dto.request.UserRequest;
import com.kritsanas.shopping.dto.response.RoleResponse;
import com.kritsanas.shopping.dto.response.UserResponse;
import com.kritsanas.shopping.jpa.RoleRepository;
import com.kritsanas.shopping.jpa.UserRepository;
import com.kritsanas.shopping.model.role.Role;
import com.kritsanas.shopping.model.user.User;
import com.kritsanas.shopping.service.tool.CreateTool;
import com.kritsanas.shopping.service.tool.UpdateTool;
import com.kritsanas.shopping.service.tool.DeleteTool;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final CreateTool createTool;
    private final UpdateTool updateTool;
    private final DeleteTool deleteTool;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByUsername(username)
                .map(user -> org.springframework.security.core.userdetails.User.builder()
                        .username(user.getUsername())
                        .password(user.getPassword())
                        .roles(user.getRole() != null ? user.getRole().getName() : "USER")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    public List<UserResponse> readAll() {
        return userRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public UserResponse readOne(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found: " + id));
        return toResponse(user);
    }

    public void create(UserRequest request) {
        User user = toModel(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        createTool.stamp(user);
        userRepository.save(user);
    }

    public void update(Long id, UserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found: " + id));
        user.setUsername(request.getUsername());
        user.setPassword(request.getPassword());
        user.setEmail(request.getEmail());
        user.setRole(findRole(request.getRoleId()));
        updateTool.stamp(user);
        userRepository.save(user);
    }

    public void delete(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found: " + id));
        deleteTool.stamp(user);
        userRepository.save(user);
    }

    private User toModel(UserRequest request) {
        return User.builder()
                .username(request.getUsername())
                .password(request.getPassword())
                .email(request.getEmail())
                .role(findRole(request.getRoleId()))
                .build();
    }

    private UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole() != null ? toRoleResponse(user.getRole()) : null)
                .build();
    }

    private RoleResponse toRoleResponse(Role role) {
        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .build();
    }

    public Long getRoleIdByUsername(String username) {
        return userRepository.findByUsername(username)
                .map(user -> user.getRole() != null ? user.getRole().getId() : null)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    private Role findRole(Long roleId) {
        return roleRepository.findById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleId));
    }
}
