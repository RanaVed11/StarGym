package com.stargym.config;

import com.stargym.entity.*;
import com.stargym.repository.MemberRepository;
import com.stargym.repository.PlanRepository;
import com.stargym.repository.TrainerRepository;
import com.stargym.repository.UserRepository;
import com.stargym.service.SettingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Owner onboarding: the first owner is created from the OWNER_EMAIL environment variable (an administrator-controlled
 * step). There is NO password anywhere: the owner signs in with an emailed code like everybody else.
 * With SEED_DEMO_DATA=true (dev only) a demo staff, member, trainer and sample plans are added.
 */
@Component
public class DataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository users;
    private final MemberRepository members;
    private final PlanRepository plans;
    private final TrainerRepository trainers;
    private final PasswordEncoder encoder;
    private final SettingsService settings;
    private final String ownerEmail, ownerName;
    private final boolean seedDemo;

    public DataSeeder(UserRepository users, MemberRepository members, PlanRepository plans, TrainerRepository trainers,
                      PasswordEncoder encoder, SettingsService settings,
                      @Value("${app.owner.email:}") String ownerEmail,
                      @Value("${app.owner.full-name}") String ownerName,
                      @Value("${app.seed-demo-data:false}") boolean seedDemo) {
        this.users = users;
        this.members = members;
        this.plans = plans;
        this.trainers = trainers;
        this.encoder = encoder;
        this.settings = settings;
        this.ownerEmail = ownerEmail == null ? "" : ownerEmail.trim().toLowerCase();
        this.ownerName = ownerName;
        this.seedDemo = seedDemo;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        settings.get(); // make sure the settings row exists
        if (users.countByRole(Role.OWNER) == 0) {
            if (ownerEmail.isBlank() || !ownerEmail.contains("@")) {
                throw new IllegalStateException("Set OWNER_EMAIL to the owner's email address to create the first owner account");
            }
            users.save(newUser(ownerEmail, ownerName, Role.OWNER));
            log.info("Created owner account for {}", ownerEmail);
        }
        if (seedDemo) {
            if (!users.existsByUsernameIgnoreCase("staff@stargym.local")) {
                User s = newUser("staff@stargym.local", "Demo Staff", Role.STAFF);
                s.setPosition("Front desk");
                s.setJoiningDate(LocalDate.now());
                users.save(s);
                log.info("Created DEMO staff staff@stargym.local (dev only)");
            }
            if (!users.existsByUsernameIgnoreCase("member@stargym.local")) {
                User u = users.save(newUser("member@stargym.local", "Demo Member", Role.MEMBER));
                Member m = new Member();
                m.setFullName("Demo Member");
                m.setPhone("9000000001");
                m.setEmail("member@stargym.local");
                m.setUserId(u.getId());
                m.setCreatedBy("seed");
                m = members.save(m);
                m.setMemberCode("GYM-" + (10000 + m.getId()));
                log.info("Created DEMO member member@stargym.local (dev only)");
            }
            if (plans.count() == 0) {
                addPlan("Monthly", 1, "1500", "0", "Gym floor access");
                addPlan("Quarterly", 3, "4000", "0", "Gym floor access + 1 diet consult");
                addPlan("Half-Yearly", 6, "7000", "0", "Gym floor access + diet consults");
                addPlan("Yearly", 12, "12000", "0", "All benefits, best value");
            }
            if (trainers.count() == 0) {
                Trainer t = new Trainer();
                t.setFullName("Demo Trainer");
                t.setSpecialization("Strength & conditioning");
                trainers.save(t);
            }
        }
    }

    private User newUser(String email, String name, Role role) {
        User u = new User();
        u.setUsername(email);
        u.setEmail(email);
        u.setFullName(name);
        u.setRole(role);
        // Passwordless: this random hash only fills the NOT NULL column and can never be used to sign in.
        u.setPasswordHash(encoder.encode(UUID.randomUUID().toString()));
        return u;
    }

    private void addPlan(String name, int months, String price, String discount, String benefits) {
        MembershipPlan p = new MembershipPlan();
        p.setName(name);
        p.setDurationValue(months);
        p.setDurationUnit(DurationUnit.MONTHS);
        p.setPrice(new BigDecimal(price));
        p.setDiscount(new BigDecimal(discount));
        p.setBenefits(benefits);
        plans.save(p);
    }
}
