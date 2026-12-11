package com.stargym.repository;

import com.stargym.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByDedupeKey(String dedupeKey);

    // Owner / staff notifications (memberId is null)
    Page<Notification> findByMemberIdIsNull(Pageable pageable);
    Page<Notification> findByMemberIdIsNullAndSeenFalse(Pageable pageable);
    long countByMemberIdIsNullAndSeenFalse();

    @Modifying(clearAutomatically = true)
    @Query("update Notification n set n.seen = true where n.seen = false and n.memberId is null")
    int markAllSeen();

    // Member notifications
    Page<Notification> findByMemberId(Long memberId, Pageable pageable);
    long countByMemberIdAndSeenFalse(Long memberId);
}
