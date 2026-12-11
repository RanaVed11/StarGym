package com.stargym.repository;

import com.stargym.entity.EmailOutbox;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailOutboxRepository extends JpaRepository<EmailOutbox, Long> {
    boolean existsByDedupeKey(String dedupeKey);
    List<EmailOutbox> findTop50ByStatusInAndAttemptsLessThanOrderByIdAsc(Collection<String> statuses, int attempts);
}
