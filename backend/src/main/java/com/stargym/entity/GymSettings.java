package com.stargym.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Single row with id = 1. */
@Entity
@Table(name = "gym_settings")
@Getter @Setter @NoArgsConstructor
public class GymSettings {
    @Id
    private Long id = 1L;
    @Column(nullable = false, length = 100)
    private String gymName = "My Gym";
    @Column(length = 255)
    private String upiQrFile;
    @Column(length = 80)
    private String upiId;
    @Column(nullable = false, length = 40)
    private String reminderDays = "7,3,1";
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private RenewalRule renewalRule = RenewalRule.FROM_TODAY;
    /** % of the final amount that must be paid before a membership becomes ACTIVE. */
    @Column(nullable = false)
    private int activationPercent = 100;
    @Column(length = 20)
    private String contactPhone;
    @Column(length = 150)
    private String contactEmail;
    @Column(length = 300)
    private String address;
    /** Owner decides whether receptionists may assign trainers. */
    @Column(nullable = false)
    private boolean staffCanAssignTrainer = false;
}
