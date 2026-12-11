package com.stargym.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "attendance", indexes = {
        @Index(name = "idx_att_date", columnList = "attendanceDate"),
        @Index(name = "idx_att_member_date", columnList = "member_id,attendanceDate")})
@Getter @Setter @NoArgsConstructor
public class Attendance {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "member_id")
    private Member member;
    @Column(nullable = false)
    private LocalDate attendanceDate;
    @Column(nullable = false)
    private LocalDateTime checkInAt;
    private LocalDateTime checkOutAt;
    @Column(length = 60)
    private String recordedBy;
    @Column(length = 200)
    private String notes;
}
