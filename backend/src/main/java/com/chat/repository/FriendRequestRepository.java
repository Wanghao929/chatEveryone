package com.chat.repository;

import com.chat.entity.FriendRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface FriendRequestRepository extends JpaRepository<FriendRequest, Long> {
    List<FriendRequest> findByToUserIdAndStatus(Long toUserId, String status);
    List<FriendRequest> findByFromUserIdAndStatus(Long fromUserId, String status);
    Optional<FriendRequest> findByFromUserIdAndToUserIdAndStatus(Long fromUserId, Long toUserId, String status);

    @Modifying
    @Query("UPDATE FriendRequest f SET f.status = ?3 WHERE f.id = ?1 AND f.toUserId = ?2")
    int updateStatus(Long id, Long toUserId, String status);
}
