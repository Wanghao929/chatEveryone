package com.chat.controller;

import com.chat.dto.ApiResponse;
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
        String username = jwtUtil.getUsernameFromToken(token);
        User user = userService.findByUsername(username).orElse(null);
        if (user == null) return ApiResponse.error(404, "用户不存在");

        Map<String, Object> data = new HashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("nickname", user.getNickname());
        data.put("avatar", user.getAvatar());
        return ApiResponse.success(data);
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
