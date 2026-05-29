package com.chat.repository;

import com.chat.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    @Query("SELECT m FROM Message m WHERE (m.fromUserId = ?1 AND m.toUserId = ?2) OR (m.fromUserId = ?2 AND m.toUserId = ?1) ORDER BY m.createdAt DESC")
    List<Message> findConversation(Long user1, Long user2, Pageable pageable);

    /** 查询两个用户之间的最新一条消息（用于聊天列表预览） */
    @Query("SELECT m FROM Message m WHERE (m.fromUserId = ?1 AND m.toUserId = ?2) OR (m.fromUserId = ?2 AND m.toUserId = ?1) ORDER BY m.createdAt DESC")
    List<Message> findLatestMessage(Long user1, Long user2, Pageable pageable);

    @Modifying
    @Query("UPDATE Message m SET m.isRead = true WHERE m.fromUserId = ?1 AND m.toUserId = ?2 AND m.isRead = false")
    int markAsRead(Long fromUserId, Long toUserId);

    @Query("SELECT COUNT(m) FROM Message m WHERE m.toUserId = ?1 AND m.isRead = false")
    long countUnread(Long userId);

    /** 统计某个好友发给当前用户的未读消息数 */
    @Query("SELECT COUNT(m) FROM Message m WHERE m.fromUserId = ?1 AND m.toUserId = ?2 AND m.isRead = false")
    long countUnreadFromUser(Long fromUserId, Long toUserId);
}
