package com.stargym.repository;

import com.stargym.entity.Attendance;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findFirstByMemberIdAndAttendanceDateAndCheckOutAtIsNull(Long memberId, LocalDate date);
    long countByAttendanceDate(LocalDate date);
    long countByAttendanceDateAndCheckOutAtIsNull(LocalDate date);

    @EntityGraph(attributePaths = {"member"})
    List<Attendance> findByAttendanceDateOrderByCheckInAtDesc(LocalDate date);

    @EntityGraph(attributePaths = {"member"})
    List<Attendance> findByAttendanceDateAndCheckOutAtIsNullOrderByCheckInAtDesc(LocalDate date);

    @EntityGraph(attributePaths = {"member"})
    List<Attendance> findTop100ByMemberIdOrderByCheckInAtDesc(Long memberId);
}
