package com.stargym.repository;

import com.stargym.entity.GymSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GymSettingsRepository extends JpaRepository<GymSettings, Long> {
}
