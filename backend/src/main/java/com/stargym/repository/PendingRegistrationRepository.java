package com.stargym.repository;

import com.stargym.entity.PendingRegistration;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PendingRegistrationRepository extends JpaRepository<PendingRegistration, Long> {
    Optional<PendingRegistration> findFirstByEmailIgnoreCaseOrderByIdDesc(String email);
    void deleteByEmailIgnoreCase(String email);
}
