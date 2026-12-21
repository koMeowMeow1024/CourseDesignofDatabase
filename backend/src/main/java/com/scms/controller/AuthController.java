package com.scms.controller;

import com.scms.common.Result;
import com.scms.dto.ChangePasswordRequest;
import com.scms.dto.LoginRequest;
import com.scms.dto.LoginResponse;
import com.scms.dto.UserInfoResponse;
import com.scms.security.LoginUser;
import com.scms.security.SecurityUtils;
import com.scms.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok(authService.login(req));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        // JWT 无状态，前端丢弃 token 即可；服务端保持幂等成功
        return Result.ok();
    }

    @GetMapping("/me")
    public Result<UserInfoResponse> me() {
        LoginUser current = SecurityUtils.getCurrentUser();
        return Result.ok(authService.me(current));
    }

    @PostMapping("/change-password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        LoginUser current = SecurityUtils.getCurrentUser();
        authService.changePassword(current, req);
        return Result.ok();
    }
}
