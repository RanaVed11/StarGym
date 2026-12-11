package com.stargym.repository;

import com.stargym.entity.Payment;
import com.stargym.entity.PaymentMethod;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long>, JpaSpecificationExecutor<Payment> {
    Optional<Payment> findByIdempotencyKey(String key);
    List<Payment> findTop50ByMemberIdOrderByPaidAtDesc(Long memberId);
    boolean existsByMethodAndTransactionRef(PaymentMethod method, String transactionRef);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.refundOfId = :paymentId and p.type = com.stargym.entity.PaymentType.REFUND")
    BigDecimal sumRefunded(@Param("paymentId") Long paymentId);

    /** Net revenue = payments - refunds, computed by the database. */
    @Query("select sum(case when p.type = com.stargym.entity.PaymentType.PAYMENT then p.amount else -p.amount end) "
            + "from Payment p where p.paidAt >= :from and p.paidAt < :to")
    BigDecimal netBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select sum(case when p.type = com.stargym.entity.PaymentType.PAYMENT then p.amount else -p.amount end) from Payment p")
    BigDecimal netAll();

    @Query("select p.method, sum(case when p.type = com.stargym.entity.PaymentType.PAYMENT then p.amount else -p.amount end) "
            + "from Payment p where p.paidAt >= :from and p.paidAt < :to group by p.method")
    List<Object[]> methodDistribution(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @EntityGraph(attributePaths = {"member"})
    @Query("select p from Payment p where p.paidAt >= :from and p.paidAt < :to order by p.paidAt desc")
    List<Payment> findForExport(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);
}
