package com.chat.service;

import com.chat.entity.Friend;
import com.chat.entity.FriendRequest;
import com.chat.entity.Message;
import com.chat.entity.User;
import com.chat.repository.FriendRepository;
import com.chat.repository.FriendRequestRepository;
import com.chat.repository.MessageRepository;
import com.chat.repository.UserRepository;
import com.chat.websocket.ChatWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FriendService {

    private final FriendRepository friendRepository;
    private final FriendRequestRepository friendRequestRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final ChatWebSocketHandler chatWebSocketHandler;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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

    /**
     * 获取好友列表（含最后一条消息预览，按最近聊天排序）
     * 
     * 遍历当前用户的所有好友，对每个好友：
     *   1. 填充基础信息（用户名、昵称、头像、在线状态）
     *   2. 查询与该好友的最后一条消息，提取内容预览和时间
     *   3. 按最后消息时间降序排列（最近聊天的排前面，无消息的排最后）
     */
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

            // 查询该好友与当前用户的最后一条消息
            List<Message> lastMsgs = messageRepository.findLatestMessage(
                    userId, f.getFriendId(), PageRequest.of(0, 1));
            if (!lastMsgs.isEmpty()) {
                Message last = lastMsgs.get(0);
                map.put("lastMsg", last.getContent());
                map.put("lastMsgTime", last.getCreatedAt().format(FMT));
                map.put("lastMsgSort", last.getCreatedAt().toString()); // 用于排序
            } else {
                map.put("lastMsg", null);
                map.put("lastMsgTime", null);
                map.put("lastMsgSort", "0"); // 无消息的排最后
            }

            // 统计该好友发给当前用户的未读消息数
            long unread = messageRepository.countUnreadFromUser(f.getFriendId(), userId);
            map.put("unread", unread);

            return map;
        })
        // 按最后消息时间降序，无消息的排最后
        .sorted((a, b) -> {
            String sa = (String) a.getOrDefault("lastMsgSort", "0");
            String sb = (String) b.getOrDefault("lastMsgSort", "0");
            return sb.compareTo(sa); // 降序：时间大的在前
        })
        .collect(Collectors.toList());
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
