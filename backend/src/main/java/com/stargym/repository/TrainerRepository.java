package com.stargym.repository;

import com.stargym.entity.Trainer;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainerRepository extends JpaRepository<Trainer, Long> {
    List<Trainer> findAllByOrderByFullNameAsc();
    List<Trainer> findByActiveTrueOrderByFullNameAsc();
}
