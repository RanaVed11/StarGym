package com.stargym.repository;

import com.stargym.entity.Membership;
import com.stargym.entity.MembershipStatus;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MembershipRepository extends JpaRepository<Membership, Long>, JpaSpecificationExecutor<Membership> {

    /** Row lock: two simultaneous payments / renewals on the same membership run one after the other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Membership m where m.id = :id")
    Optional<Membership> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"member", "plan"})
    List<Membership> findByMemberIdOrderByStartDateDesc(Long memberId);

    /** Newest end date first, so the caller can pick the "current" membership per member from one query. */
    @Query("select m from Membership m where m.member.id in :ids and m.status <> com.stargym.entity.MembershipStatus.CANCELLED order by m.endDate desc")
    List<Membership> findForMembers(@Param("ids") Collection<Long> ids);

    @Query("select m from Membership m where m.member.id = :memberId and m.status = com.stargym.entity.MembershipStatus.ACTIVE "
            + "and m.startDate <= :today and m.endDate >= :today order by m.endDate desc")
    List<Membership> findCovering(@Param("memberId") Long memberId, @Param("today") LocalDate today);

    @Query("select count(m) > 0 from Membership m where m.member.id = :memberId and m.status <> com.stargym.entity.MembershipStatus.CANCELLED "
            + "and m.startDate <= :end and m.endDate >= :start")
    boolean existsOverlap(@Param("memberId") Long memberId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("select max(m.endDate) from Membership m where m.member.id = :memberId and m.status <> com.stargym.entity.MembershipStatus.CANCELLED")
    LocalDate findLatestEndDate(@Param("memberId") Long memberId);

    boolean existsByRenewedFromIdAndStatusNot(Long renewedFromId, MembershipStatus status);

    @EntityGraph(attributePaths = {"member", "plan"})
    Page<Membership> findByStatusAndEndDateBetween(MembershipStatus status, LocalDate from, LocalDate to, Pageable pageable);

    @EntityGraph(attributePaths = {"member", "plan"})
    List<Membership> findByStatusAndEndDate(MembershipStatus status, LocalDate date);

    long countByStatus(MembershipStatus status);
    long countByStatusAndEndDateBetween(MembershipStatus status, LocalDate from, LocalDate to);

    @Query("select coalesce(sum(m.pendingAmount), 0) from Membership m where m.status <> com.stargym.entity.MembershipStatus.CANCELLED and m.pendingAmount > 0")
    BigDecimal sumPending();

    @Query("select count(m) from Membership m where m.status <> com.stargym.entity.MembershipStatus.CANCELLED and m.pendingAmount > 0")
    long countPending();

    @Query("select m.plan.name, count(m) from Membership m where m.status <> com.stargym.entity.MembershipStatus.CANCELLED group by m.plan.name order by count(m) desc")
    List<Object[]> planDistribution();

    @Modifying(clearAutomatically = true)
    @Query("update Membership m set m.status = com.stargym.entity.MembershipStatus.EXPIRED "
            + "where m.status = com.stargym.entity.MembershipStatus.ACTIVE and m.endDate < :today")
    int expireOld(@Param("today") LocalDate today);
}
