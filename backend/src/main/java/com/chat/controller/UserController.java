package com.chat.controller;

import com.chat.dto.ApiResponse;
import com.chat.dto.UpdateProfileRequest;
import com.chat.entity.User;
import com.chat.service.UserService;
import com.chat.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> getCurrentUser(@RequestHeader("Authorization") String auth) {
        String token = auth.substring(7);
        Long userId = jwtUtil.getUserIdFromToken(token);
        return ApiResponse.success(userService.getProfile(userId));
    }

    @GetMapping("/profile")
    public ApiResponse<Map<String, Object>> getProfile(@RequestHeader("Authorization") String auth) {
        String token = auth.substring(7);
        Long userId = jwtUtil.getUserIdFromToken(token);
        return ApiResponse.success(userService.getProfile(userId));
    }

    @PutMapping("/profile")
    public ApiResponse<Map<String, Object>> updateProfile(
            @RequestHeader("Authorization") String auth,
            @RequestBody UpdateProfileRequest request) {
        try {
            String token = auth.substring(7);
            Long userId = jwtUtil.getUserIdFromToken(token);
            Map<String, Object> result = userService.updateProfile(
                    userId, request.getNickname(), request.getEmail());
            return ApiResponse.success("个人信息更新成功", result);
        } catch (RuntimeException e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }

    @GetMapping("/search")
    public ApiResponse<List<Map<String, Object>>> searchUsers(
            @RequestParam String keyword,
            @RequestHeader("Authorization") String auth) {
        String token = auth.substring(7);
        Long userId = jwtUtil.getUserIdFromToken(token);
        List<User> users = userService.searchUsers(keyword, userId);
        List<Map<String, Object>> result = users.stream().map(u -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("nickname", u.getNickname());
            m.put("avatar", u.getAvatar());
            return m;
        }).collect(Collectors.toList());
        return ApiResponse.success(result);
    }
}
