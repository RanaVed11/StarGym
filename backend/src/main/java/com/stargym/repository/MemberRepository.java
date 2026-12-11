package com.stargym.repository;

import com.stargym.entity.Member;
import com.stargym.entity.MemberStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemberRepository extends JpaRepository<Member, Long>, JpaSpecificationExecutor<Member> {
    boolean existsByPhone(String phone);
    boolean existsByEmailIgnoreCase(String email);
    Optional<Member> findByMemberCodeIgnoreCase(String memberCode);
    Optional<Member> findByPhone(String phone);
    Optional<Member> findByEmailIgnoreCase(String email);
    Optional<Member> findByUserId(Long userId);
    org.springframework.data.domain.Page<Member> findByPersonalTrainerRequiredTrueAndTrainerIdIsNull(org.springframework.data.domain.Pageable pageable);
    long countByPersonalTrainerRequiredTrueAndTrainerIdIsNull();
    long countByStatus(MemberStatus status);
    long countByRegisteredAtBetween(LocalDateTime from, LocalDateTime to);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.id = :id")
    Optional<Member> findByIdForUpdate(@Param("id") Long id);
}
