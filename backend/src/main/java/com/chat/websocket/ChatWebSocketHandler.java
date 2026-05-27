package com.chat.websocket;

import com.chat.entity.Message;
import com.chat.repository.MessageRepository;
import com.chat.util.JwtUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final MessageRepository messageRepository;
    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final Map<Long, WebSocketSession> onlineUsers = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long userId = extractUserId(session);
        if (userId != null) {
            onlineUsers.put(userId, session);
            log.info("User {} connected, online: {}", userId, onlineUsers.size());
            // 通知好友上线
            sendOnlineStatus(userId, "online");
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage textMessage) throws Exception {
        Long userId = extractUserId(session);
        if (userId == null) return;

        JsonNode node = objectMapper.readTree(textMessage.getPayload());
        String type = node.get("type").asText();

        if ("message".equals(type)) {
            handleChatMessage(userId, node);
        } else if ("heartbeat".equals(type)) {
            session.sendMessage(new TextMessage("{\"type\":\"heartbeat_ack\"}"));
        }
    }

    private void handleChatMessage(Long fromUserId, JsonNode node) throws IOException {
        Long toUserId = node.get("toUserId").asLong();
        String content = node.get("content").asText();

        // 保存到数据库
        Message message = Message.builder()
                .fromUserId(fromUserId)
                .toUserId(toUserId)
                .content(content)
                .isRead(false)
                .createdAt(LocalDateTime.now())
                .build();
        messageRepository.save(message);

        // 构建返回消息
        Map<String, Object> payload = Map.of(
                "type", "message",
                "id", message.getId(),
                "fromUserId", fromUserId,
                "toUserId", toUserId,
                "content", content,
                "createdAt", message.getCreatedAt().toString()
        );
        String json = objectMapper.writeValueAsString(payload);

        // 发送给接收方
        WebSocketSession receiverSession = onlineUsers.get(toUserId);
        if (receiverSession != null && receiverSession.isOpen()) {
            receiverSession.sendMessage(new TextMessage(json));
        }

        // 发送确认给发送方
        WebSocketSession senderSession = onlineUsers.get(fromUserId);
        if (senderSession != null && senderSession.isOpen()) {
            senderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(
                    Map.of("type", "message_sent", "messageId", message.getId(), "toUserId", toUserId)
            )));
        }
    }

    private void sendOnlineStatus(Long userId, String status) throws IOException {
        Map<String, Object> payload = Map.of(
                "type", "friend_status",
                "userId", userId,
                "status", status
        );
        String json = objectMapper.writeValueAsString(payload);
        for (WebSocketSession s : onlineUsers.values()) {
            if (s.isOpen()) s.sendMessage(new TextMessage(json));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = extractUserId(session);
        if (userId != null) {
            onlineUsers.remove(userId);
            try {
                sendOnlineStatus(userId, "offline");
            } catch (IOException ignored) {}
        }
    }

    private Long extractUserId(WebSocketSession session) {
        URI uri = session.getUri();
        if (uri == null) return null;
        String query = uri.getQuery();
        if (query == null) return null;
        for (String param : query.split("&")) {
            String[] kv = param.split("=", 2);
            if (kv.length == 2 && "token".equals(kv[0])) {
                if (jwtUtil.validateToken(kv[1])) {
                    return jwtUtil.getUserIdFromToken(kv[1]);
                }
            }
        }
        return null;
    }

    public boolean isUserOnline(Long userId) {
        WebSocketSession session = onlineUsers.get(userId);
        return session != null && session.isOpen();
    }
}
