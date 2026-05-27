package com.chat.service;

import com.chat.entity.Friend;
import com.chat.entity.FriendRequest;
import com.chat.entity.User;
import com.chat.repository.FriendRepository;
import com.chat.repository.FriendRequestRepository;
import com.chat.repository.UserRepository;
import com.chat.websocket.ChatWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FriendService {

    private final FriendRepository friendRepository;
    private final FriendRequestRepository friendRequestRepository;
    private final UserRepository userRepository;
    private final ChatWebSocketHandler chatWebSocketHandler;

    public Map<String, Object> sendRequest(Long fromUserId, Long toUserId) {
        if (fromUserId.equals(toUserId)) {
            throw new RuntimeException("不能添加自己为好友");
        }
        if (friendRepository.existsByUserIdAndFriendId(fromUserId, toUserId)) {
            throw new RuntimeException("已经是好友了");
        }
        Optional<FriendRequest> existing = friendRequestRepository
                .findByFromUserIdAndToUserIdAndStatus(fromUserId, toUserId, "pending");
        if (existing.isPresent()) {
            throw new RuntimeException("已发送过好友请求");
        }

        FriendRequest request = FriendRequest.builder()
                .fromUserId(fromUserId)
                .toUserId(toUserId)
                .status("pending")
                .build();
        friendRequestRepository.save(request);

        Map<String, Object> result = new HashMap<>();
        result.put("requestId", request.getId());
        result.put("status", "pending");
        return result;
    }

    @Transactional
    public void acceptRequest(Long requestId, Long currentUserId) {
        FriendRequest fr = friendRequestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("请求不存在"));
        if (!fr.getToUserId().equals(currentUserId)) {
            throw new RuntimeException("无权操作");
        }
        if (!"pending".equals(fr.getStatus())) {
            throw new RuntimeException("该请求已处理");
        }

        friendRequestRepository.updateStatus(requestId, currentUserId, "accepted");

        // 双向添加好友
        friendRepository.save(Friend.builder().userId(fr.getFromUserId()).friendId(fr.getToUserId()).build());
        friendRepository.save(Friend.builder().userId(fr.getToUserId()).friendId(fr.getFromUserId()).build());
    }

    @Transactional
    public void rejectRequest(Long requestId, Long currentUserId) {
        FriendRequest fr = friendRequestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("请求不存在"));
        if (!fr.getToUserId().equals(currentUserId)) {
            throw new RuntimeException("无权操作");
        }
        friendRequestRepository.updateStatus(requestId, currentUserId, "rejected");
    }

    @Transactional
    public void deleteFriend(Long userId, Long friendId) {
        friendRepository.deleteByUserIdAndFriendId(userId, friendId);
        friendRepository.deleteByUserIdAndFriendId(friendId, userId);
    }

    public List<Map<String, Object>> getFriendList(Long userId) {
        List<Friend> friends = friendRepository.findByUserId(userId);
        return friends.stream().map(f -> {
            User friend = userRepository.findById(f.getFriendId()).orElse(null);
            Map<String, Object> map = new HashMap<>();
            map.put("id", f.getFriendId());
            map.put("username", friend != null ? friend.getUsername() : "");
            map.put("nickname", friend != null ? friend.getNickname() : "");
            map.put("avatar", friend != null ? friend.getAvatar() : "");
            map.put("online", chatWebSocketHandler.isUserOnline(f.getFriendId()));
            map.put("since", f.getCreatedAt());
            return map;
        }).collect(Collectors.toList());
    }

    public List<Map<String, Object>> getPendingRequests(Long userId) {
        List<FriendRequest> requests = friendRequestRepository.findByToUserIdAndStatus(userId, "pending");
        return requests.stream().map(fr -> {
            User fromUser = userRepository.findById(fr.getFromUserId()).orElse(null);
            Map<String, Object> map = new HashMap<>();
            map.put("requestId", fr.getId());
            map.put("userId", fr.getFromUserId());
            map.put("username", fromUser != null ? fromUser.getUsername() : "");
            map.put("nickname", fromUser != null ? fromUser.getNickname() : "");
            map.put("createdAt", fr.getCreatedAt());
            return map;
        }).collect(Collectors.toList());
    }
}
