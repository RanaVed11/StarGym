package com.stargym.repository;

import com.stargym.entity.OtpToken;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtpTokenRepository extends JpaRepository<OtpToken, Long> {
    Optional<OtpToken> findFirstByEmailAndUsedFalseOrderByIdDesc(String email);
    long countByEmailAndCreatedAtAfter(String email, LocalDateTime after);
}
