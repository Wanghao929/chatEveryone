package com.chat.repository;

import com.chat.entity.PasswordResetCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PasswordResetCodeRepository extends JpaRepository<PasswordResetCode, Long> {

    /**
     * 查找最新一条未使用且未过期的验证码
     */
    Optional<PasswordResetCode> findTopByEmailAndCodeAndUsedFalseOrderByCreatedAtDesc(String email, String code);
}
