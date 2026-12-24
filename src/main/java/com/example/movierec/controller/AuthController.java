package com.example.movierec.controller;

import com.example.movierec.common.Result;
import com.example.movierec.entity.User;
import com.example.movierec.service.UserService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String DEFAULT_PASSWORD = "123456";

    private final UserService userService;

    @PostMapping("/login")
    public Result<User> login(@RequestBody LoginRequest request) {
        if (request.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        User user = userService.getById(request.getUserId());
        if (user == null) {
            throw new IllegalArgumentException("用户不存在: " + request.getUserId());
        }
        String input = request.getPassword() == null || request.getPassword().isBlank()
                ? DEFAULT_PASSWORD : request.getPassword();
        if (!input.equals(user.getPassword())) {
            throw new IllegalArgumentException("密码错误（MovieLens 演示账号默认密码 123456）");
        }
        return Result.ok(user);
    }

    @GetMapping("/users")
    public Result<List<User>> users() {
        return Result.ok(userService.list());
    }

    @Data
    public static class LoginRequest {
        private Integer userId;
        private String password;
    }
}
