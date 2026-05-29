package com.chat.controller;

import com.chat.dto.ApiResponse;
import com.chat.dto.ForgotPasswordRequest;
import com.chat.dto.LoginRequest;
import com.chat.dto.RegisterRequest;
import com.chat.dto.ResetPasswordRequest;
import com.chat.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/register")
    public ApiResponse<Map<String, Object>> register(@RequestBody RegisterRequest request) {
        try {
            Map<String, Object> result = userService.register(request);
            return ApiResponse.success("注册成功", result);
        } catch (RuntimeException e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody LoginRequest request) {
        try {
            Map<String, Object> result = userService.login(request);
            return ApiResponse.success("登录成功", result);
        } catch (RuntimeException e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Object> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        try {
            userService.sendResetCodeByEmail(request.getEmail());
            return ApiResponse.success("验证码已发送至您的邮箱，有效期5分钟", null);
        } catch (RuntimeException e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }

    @PostMapping("/reset-password")
    public ApiResponse<Object> resetPassword(@RequestBody ResetPasswordRequest request) {
        try {
            userService.resetPasswordByCode(request.getEmail(), request.getCode(), request.getNewPassword());
            return ApiResponse.success("密码重置成功", null);
        } catch (RuntimeException e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }
}
