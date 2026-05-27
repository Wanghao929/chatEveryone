package com.chat.controller;

import com.chat.dto.ApiResponse;
import com.chat.entity.Message;
import com.chat.service.MessageService;
import com.chat.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final JwtUtil jwtUtil;

    @GetMapping("/conversation/{friendId}")
    public ApiResponse<List<Map<String, Object>>> getConversation(
            @PathVariable Long friendId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestHeader("Authorization") String auth) {
        Long userId = jwtUtil.getUserIdFromToken(auth.substring(7));
        List<Message> messages = messageService.getConversation(userId, friendId, page, size);
        List<Map<String, Object>> result = messages.stream().map(m -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", m.getId());
            map.put("fromUserId", m.getFromUserId());
            map.put("toUserId", m.getToUserId());
            map.put("content", m.getContent());
            map.put("isRead", m.getIsRead());
            map.put("createdAt", m.getCreatedAt().toString());
            return map;
        }).collect(Collectors.toList());
        return ApiResponse.success(result);
    }

    @PutMapping("/read/{friendId}")
    public ApiResponse<Void> markAsRead(
            @PathVariable Long friendId,
            @RequestHeader("Authorization") String auth) {
        Long userId = jwtUtil.getUserIdFromToken(auth.substring(7));
        messageService.markAsRead(friendId, userId);
        return ApiResponse.success(null);
    }

    @GetMapping("/unread")
    public ApiResponse<Map<String, Object>> getUnreadCount(@RequestHeader("Authorization") String auth) {
        Long userId = jwtUtil.getUserIdFromToken(auth.substring(7));
        long count = messageService.getUnreadCount(userId);
        Map<String, Object> data = new HashMap<>();
        data.put("count", count);
        return ApiResponse.success(data);
    }
}
