package com.chat.controller;

import com.chat.dto.ApiResponse;
import com.chat.service.FriendService;
import com.chat.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/friends")
@RequiredArgsConstructor
public class FriendController {

    private final FriendService friendService;
    private final JwtUtil jwtUtil;

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> getFriends(@RequestHeader("Authorization") String auth) {
        Long userId = jwtUtil.getUserIdFromToken(auth.substring(7));
        return ApiResponse.success(friendService.getFriendList(userId));
    }

    @PostMapping("/request/{toUserId}")
    public ApiResponse<Map<String, Object>> sendRequest(
            @PathVariable Long toUserId,
            @RequestHeader("Authorization") String auth) {
        Long userId = jwtUtil.getUserIdFromToken(auth.substring(7));
        try {
            Map<String, Object> result = friendService.sendRequest(userId, toUserId);
            return ApiResponse.success("好友请求已发送", result);
        } catch (RuntimeException e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }

    @GetMapping("/requests/pending")
    public ApiResponse<List<Map<String, Object>>> getPendingRequests(@RequestHeader("Authorization") String auth) {
        Long userId = jwtUtil.getUserIdFromToken(auth.substring(7));
        return ApiResponse.success(friendService.getPendingRequests(userId));
    }

    @PutMapping("/request/{requestId}/accept")
    public ApiResponse<Void> acceptRequest(
            @PathVariable Long requestId,
            @RequestHeader("Authorization") String auth) {
        Long userId = jwtUtil.getUserIdFromToken(auth.substring(7));
        try {
            friendService.acceptRequest(requestId, userId);
            return ApiResponse.success("已添加好友", null);
        } catch (RuntimeException e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }

    @PutMapping("/request/{requestId}/reject")
    public ApiResponse<Void> rejectRequest(
            @PathVariable Long requestId,
            @RequestHeader("Authorization") String auth) {
        Long userId = jwtUtil.getUserIdFromToken(auth.substring(7));
        try {
            friendService.rejectRequest(requestId, userId);
            return ApiResponse.success("已拒绝", null);
        } catch (RuntimeException e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }

    @DeleteMapping("/{friendId}")
    public ApiResponse<Void> deleteFriend(
            @PathVariable Long friendId,
            @RequestHeader("Authorization") String auth) {
        Long userId = jwtUtil.getUserIdFromToken(auth.substring(7));
        friendService.deleteFriend(userId, friendId);
        return ApiResponse.success("已删除好友", null);
    }
}
