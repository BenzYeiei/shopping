package com.kritsanas.shopping.api;

import com.kritsanas.shopping.dto.request.LoginRequest;
import com.kritsanas.shopping.dto.request.UserRequest;
import com.kritsanas.shopping.dto.response.LoginResponse;
import com.kritsanas.shopping.service.JwtService;
import com.kritsanas.shopping.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final JwtService jwtService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@RequestBody UserRequest request) {
        request.setRoleId(3L);
        userService.create(request);
    }

    @GetMapping("/refresh")
    public LoginResponse refresh(@org.springframework.security.core.annotation.AuthenticationPrincipal
                                 org.springframework.security.core.userdetails.UserDetails userDetails) {
        if (userDetails == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return LoginResponse.builder()
                .token(jwtService.generateToken(userDetails))
                .roleId(userService.getRoleIdByUsername(userDetails.getUsername()))
                .build();
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
        } catch (AuthenticationException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        UserDetails userDetails = userService.loadUserByUsername(request.getUsername());
        return LoginResponse.builder()
                .token(jwtService.generateToken(userDetails))
                .roleId(userService.getRoleIdByUsername(request.getUsername()))
                .build();
    }
}
