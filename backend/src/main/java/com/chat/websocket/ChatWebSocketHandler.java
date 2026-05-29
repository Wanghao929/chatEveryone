package com.chat.websocket; // 声明包路径，属于 websocket 模块

import com.chat.entity.Message;                     // 消息实体类（对应数据库 message 表）
import com.chat.repository.MessageRepository;       // 消息表的 JPA 数据访问接口
import com.chat.util.JwtUtil;                       // JWT 工具类（生成/校验 token，提取用户 ID）
import com.fasterxml.jackson.databind.JsonNode;     // Jackson 的 JSON 树模型节点，用于解析传入的 JSON 消息
import com.fasterxml.jackson.databind.ObjectMapper; // Jackson 核心类：Java 对象 ↔ JSON 互转
import lombok.RequiredArgsConstructor;              // Lombok：为 final 字段自动生成构造函数（构造器注入）
import lombok.extern.slf4j.Slf4j;                   // Lombok：自动生成 log 日志对象
import org.springframework.stereotype.Component;     // Spring 注解：声明该类为 Spring 管理的 Bean
import org.springframework.web.socket.*;            // WebSocket 核心接口（CloseStatus, TextMessage, WebSocketSession）
import org.springframework.web.socket.handler.TextWebSocketHandler; // Spring WebSocket 基类：处理文本消息

import java.io.IOException;                         // IO 异常
import java.net.URI;                                // 统一资源标识符，用于从 WebSocket 连接 URL 中提取查询参数
import java.time.LocalDateTime;                     // Java 8 日期时间类（不含时区）
import java.util.Map;                               // 不可变键值对集合
import java.util.concurrent.ConcurrentHashMap;      // 线程安全的 HashMap，用于存储在线用户

/**
 * 聊天 WebSocket 处理器
 * 
 * 职责：
 *  1. 管理用户连接/断开（维护 onlineUsers 在线用户表）
 *  2. 接收并路由 WebSocket 消息（聊天消息 / 心跳）
 *  3. 将聊天消息持久化到数据库并转发给目标用户
 *  4. 广播用户上下线状态通知
 * 
 * 消息格式（JSON）：
 *   - 聊天消息：{"type":"message", "toUserId":1, "content":"你好"}
 *   - 心跳消息：{"type":"heartbeat"}
 *   - 状态通知：{"type":"friend_status", "userId":1, "status":"online"/"offline"}
 *   - 输入状态：{"type":"typing", "toUserId":1, "isTyping":true/false}
 */
@Slf4j          // 等价于 private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);
@Component      // 将该类标记为 Spring 组件，自动被扫描并注入容器
@RequiredArgsConstructor // 为所有 final 字段生成构造函数，Spring 通过构造函数注入依赖
public class ChatWebSocketHandler extends TextWebSocketHandler { // 继承 TextWebSocketHandler：只处理文本 WebSocket 帧

    // ---- 依赖注入 ----
    private final MessageRepository messageRepository; // 消息数据库操作接口（Spring Data JPA 自动实现）
    private final JwtUtil jwtUtil;                     // JWT 工具类，用于从连接参数中提取用户身份
    private final ObjectMapper objectMapper = new ObjectMapper(); // JSON 解析器（线程安全，可复用）

    /**
     * 在线用户表
     * key   = 用户 ID (Long)
     * value = 该用户的 WebSocket 连接会话
     * 
     * 为什么用 ConcurrentHashMap？
     *   - WebSocket 连接/断开是多线程并发的
     *   - ConcurrentHashMap 能保证线程安全，且比 HashTable 性能更好
     *   - 也可用 Map.of() + synchronized，但 ConcurrentHashMap 粒度更细
     */
    private static final Map<Long, WebSocketSession> onlineUsers = new ConcurrentHashMap<>();

    // ===========================================================================
    // 生命周期回调方法
    // ===========================================================================

    /**
     * 连接建立时回调
     * 
     * 触发时机：客户端通过 new WebSocket("ws://localhost:8080/ws?token=xxx") 连接成功时
     * 流程：
     *   1. 从 URL 参数中解析 JWT token，提取用户 ID
     *   2. 将用户加入在线表
     *   3. 广播"该用户上线"通知给所有在线好友
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long userId = extractUserId(session);       // 从连接 URL 中提取 JWT token 并解析出用户 ID
        if (userId != null) {                       // token 有效才继续
            onlineUsers.put(userId, session);        // 将当前连接存入在线用户表（同一用户重连会覆盖旧连接）
            log.info("User {} connected, online: {}", userId, onlineUsers.size()); // 记录日志
            // 广播上线状态通知给所有在线用户
            sendOnlineStatus(userId, "online");
        }
    }

    /**
     * 收到客户端发来的文本消息时回调
     * 
     * 消息分发逻辑：
     *   - type = "message"   → 转发聊天消息给目标用户
     *   - type = "heartbeat" → 回复心跳确认
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage textMessage) throws Exception {
        Long userId = extractUserId(session);                    // 从当前连接提取用户 ID（验证身份）
        if (userId == null) return;                              // 未认证用户忽略消息

        JsonNode node = objectMapper.readTree(textMessage.getPayload()); // 将 JSON 字符串解析为树结构
        String type = node.get("type").asText();                 // 提取消息类型字段

        if ("message".equals(type)) {                            // 类型为 "message" → 聊天消息
            handleChatMessage(userId, node);                     // 委托处理聊天消息（持久化+转发）
        } else if ("heartbeat".equals(type)) {                   // 类型为 "heartbeat" → 心跳检测
            session.sendMessage(new TextMessage("{\"type\":\"heartbeat_ack\"}")); // 回复心跳确认（保持连接活跃）
        } else if ("typing".equals(type)) {                      // 类型为 "typing" → 输入状态通知
            handleTypingStatus(userId, node);                    // 将输入状态转发给目标用户
        }
    }

    // ===========================================================================
    // 核心业务方法
    // ===========================================================================

    /**
     * 处理聊天消息（发送方 → 服务器 → 接收方）
     * 
     * 完整流程：
     *   1. 从 JSON 中提取接收方 ID 和消息内容
     *   2. 将消息持久化到 MySQL（使用 MessageRepository）
     *   3. 构造 JSON 响应，推送给接收方（如果在线）
     *   4. 发送"消息已送达"确认给发送方
     * 
     * @param fromUserId 发送方用户 ID（已认证）
     * @param node       客户端发来的完整 JSON 消息节点
     */
    private void handleChatMessage(Long fromUserId, JsonNode node) throws IOException {
        Long toUserId = node.get("toUserId").asLong();   // 目标用户 ID
        String content = node.get("content").asText();   // 消息文本内容

        // ---- 步骤1: 将消息写入数据库 ----
        Message message = Message.builder()              // 使用 Lombok @Builder 模式构建实体
                .fromUserId(fromUserId)                  // 发送方
                .toUserId(toUserId)                      // 接收方
                .content(content)                        // 消息内容
                .isRead(false)                           // 默认未读
                .createdAt(LocalDateTime.now())          // 创建时间为当前时间
                .build();
        messageRepository.save(message);                 // JPA save() → insert 到数据库（save 后 message.id 被回填）

        // ---- 步骤2: 构建转发给接收方的 JSON 消息 ----
        Map<String, Object> payload = Map.of(            // Java 9+ 的不可变 Map（简洁替代 new HashMap + put）
                "type", "message",                       // 消息类型标识
                "id", message.getId(),                   // 数据库中的消息 ID（前端可用来去重/排序）
                "fromUserId", fromUserId,                // 谁发的
                "toUserId", toUserId,                    // 发给谁
                "content", content,                      // 消息内容
                "createdAt", message.getCreatedAt().toString() // 发送时间戳
        );
        String json = objectMapper.writeValueAsString(payload); // Map → JSON 字符串

        // ---- 步骤3: 推送给接收方（如果对方在线） ----
        WebSocketSession receiverSession = onlineUsers.get(toUserId); // 从在线表查找接收方的连接
        if (receiverSession != null && receiverSession.isOpen()) {    // 接收方在线且连接未关闭
            receiverSession.sendMessage(new TextMessage(json));       // 通过 WebSocket 实时推送消息
        }
        // 注：如果接收方不在线，消息已存数据库，后续可通过 HTTP API 拉取离线消息

        // ---- 步骤4: 回送"发送成功"确认给发送方 ----
        WebSocketSession senderSession = onlineUsers.get(fromUserId); // 获取发送方自己的连接
        if (senderSession != null && senderSession.isOpen()) {        // 发送方仍在线
            senderSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(
                    Map.of(
                            "type", "message_sent",    // 确认类型：消息已送达服务器
                            "messageId", message.getId(), // 返回数据库消息 ID（前端可标记该消息已持久化）
                            "toUserId", toUserId       // 目标用户 ID
                    )
            )));
        }
    }

    /**
     * 处理输入状态通知（发送方 → 接收方，纯转发，不持久化）
     * 
     * 流程：
     *   1. 从 JSON 中提取接收方 ID 和 typing 状态
     *   2. 直接转发给目标用户（不存数据库，仅实时提示）
     * 
     * @param fromUserId 发送方用户 ID（正在输入的人）
     * @param node       客户端发来的 JSON 节点
     */
    private void handleTypingStatus(Long fromUserId, JsonNode node) throws IOException {
        Long toUserId = node.get("toUserId").asLong();           // 目标用户 ID
        boolean isTyping = node.get("isTyping").asBoolean();     // true=正在输入, false=停止输入

        WebSocketSession receiverSession = onlineUsers.get(toUserId);
        if (receiverSession != null && receiverSession.isOpen()) {
            receiverSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(
                    Map.of(
                            "type", "typing",          // 消息类型
                            "fromUserId", fromUserId,  // 谁在输入
                            "isTyping", isTyping       // 输入或停止
                    )
            )));
        }
    }

    /**
     * 广播用户上线/下线状态给所有在线用户
     * 
     * 使用场景：
     *   - 用户连接成功 → status = "online"
     *   - 用户断开连接 → status = "offline"
     * 
     * 广播策略：发给所有在线用户（不仅仅是好友）
     * 前端根据 userId 判断是否为自己的好友，再决定是否更新 UI
     * 
     * @param userId 状态变化的用户 ID
     * @param status "online" 或 "offline"
     */
    private void sendOnlineStatus(Long userId, String status) throws IOException {
        Map<String, Object> payload = Map.of(
                "type", "friend_status",  // 消息类型：好友状态变化
                "userId", userId,         // 哪个用户的状态变了
                "status", status          // 新状态：online / offline
        );
        String json = objectMapper.writeValueAsString(payload); // 序列化为 JSON
        for (WebSocketSession s : onlineUsers.values()) {       // 遍历所有在线用户的 WebSocket 连接
            if (s.isOpen()) s.sendMessage(new TextMessage(json)); // 向每个在线用户推送状态变化
        }
    }

    /**
     * 连接关闭时回调
     * 
     * 触发时机：
     *   - 用户主动关闭浏览器/标签页
     *   - 网络断开
     *   - 服务器主动关闭连接
     * 
     * 操作：
     *   1. 从在线用户表中移除该用户
     *   2. 广播下线状态通知
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = extractUserId(session);                    // 从关闭的连接中提取用户 ID
        if (userId != null) {
            onlineUsers.remove(userId);                         // 从在线表中移除（线程安全）
            try {
                sendOnlineStatus(userId, "offline");            // 广播该用户下线通知
            } catch (IOException ignored) {
                // 关闭阶段发生 IO 异常不影响核心逻辑（连接已断，推送失败可忽略）
            }
        }
    }

    // ===========================================================================
    // 辅助方法
    // ===========================================================================

    /**
     * 从 WebSocket 连接 URL 的查询参数中提取用户 ID
     * 
     * 连接 URL 示例：
     *   ws://localhost:8080/ws?token=eyJhbGciOiJIUzI1NiJ9...
     *                           ↑──────────────────↑
     *                           这是 JWT token（查询参数）
     * 
     * 解析流程：
     *   1. 获取连接 URI（如 /ws?token=xxx）
     *   2. 提取查询字符串（?key=value&...部分）
     *   3. 按 & 分割参数，遍历查找 token 参数
     *   4. 校验 JWT 有效性
     *   5. 从 JWT 中解析出用户 ID
     * 
     * @param session WebSocket 连接会话
     * @return 解析出的用户 ID，失败返回 null
     */
    private Long extractUserId(WebSocketSession session) {
        URI uri = session.getUri();                              // 获取连接的完整 URI
        if (uri == null) return null;                            // URI 为空（异常情况），返回 null
        String query = uri.getQuery();                           // 获取 ? 后面的查询字符串
        if (query == null) return null;                          // 没有查询参数，返回 null
        for (String param : query.split("&")) {                  // 按 & 分割成多个 key=value 参数
            String[] kv = param.split("=", 2);                   // 按 = 分割，限制切割 2 份（value 中可能含 =）
            if (kv.length == 2 && "token".equals(kv[0])) {       // 找到名为 token 的参数
                if (jwtUtil.validateToken(kv[1])) {              // 校验 JWT 是否有效（签名、过期等）
                    return jwtUtil.getUserIdFromToken(kv[1]);    // 从 token payload 中提取 userId 字段
                }
            }
        }
        return null;                                             // 未找到有效 token，返回 null（匿名/非法连接）
    }

    /**
     * 判断指定用户是否在线
     * 
     * @param userId 要查询的用户 ID
     * @return true = 在线，false = 离线
     */
    public boolean isUserOnline(Long userId) {
        WebSocketSession session = onlineUsers.get(userId);      // 从在线表查找该用户的连接
        return session != null && session.isOpen();              // 既要存在连接，又要连接处于打开状态
    }
}
