package com.chat.repository;

import com.chat.entity.Friend;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

public interface FriendRepository extends JpaRepository<Friend, Long> {
    List<Friend> findByUserId(Long userId);
    boolean existsByUserIdAndFriendId(Long userId, Long friendId);

    @Modifying
    @Transactional
    @Query("DELETE FROM Friend f WHERE f.userId = ?1 AND f.friendId = ?2")
    void deleteByUserIdAndFriendId(Long userId, Long friendId);
}
