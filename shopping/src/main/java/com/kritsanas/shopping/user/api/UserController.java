package com.kritsanas.shopping.user.api;

import com.kritsanas.shopping.user.dto.request.UserRequest;
import com.kritsanas.shopping.user.dto.response.UserResponse;
import com.kritsanas.shopping.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public List<UserResponse> readAll() {
        return userService.readAll();
    }

    @GetMapping("/{id}")
    public UserResponse readOne(@PathVariable Long id) {
        return userService.readOne(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@RequestBody UserRequest request) {
        userService.create(request);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable Long id, @RequestBody UserRequest request) {
        userService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        userService.delete(id);
    }
}
