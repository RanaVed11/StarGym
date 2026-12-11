package com.stargym.service;

import com.stargym.dto.StaffDtos.*;
import com.stargym.entity.Role;
import com.stargym.entity.User;
import com.stargym.exception.BusinessException;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.UserRepository;
import com.stargym.security.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Owner-only module (enforced in the controller). Staff accounts always get ROLE_STAFF; owners cannot be created here. */
@Service
@Transactional
public class StaffService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    public StaffService(UserRepository users, PasswordEncoder encoder, AuditService audit) {
        this.users = users;
        this.encoder = encoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<StaffResponse> list() {
        return users.findByRoleOrderByFullNameAsc(Role.STAFF).stream().map(StaffResponse::from).toList();
    }

    public StaffResponse create(StaffRequest r) {
        String email = OtpService.normalize(r.email());
        if (users.existsByUsernameIgnoreCase(email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "This email already has an account");
        }
        User u = new User();
        u.setUsername(email);            // the email IS the login name
        u.setEmail(email);
        // No password exists for staff; this random hash only satisfies the NOT NULL column and can never be typed.
        u.setPasswordHash(encoder.encode(UUID.randomUUID().toString()));
        u.setRole(Role.STAFF);
        u.setActive(true);
        apply(u, r);
        u = users.save(u);
        audit.log("STAFF_CREATED", "User", u.getId(), "Created staff " + u.getUsername());
        return StaffResponse.from(u);
    }

    public StaffResponse update(Long id, StaffRequest r) {
        User u = findStaff(id);
        String email = OtpService.normalize(r.email());
        if (!email.equals(u.getUsername()) && users.existsByUsernameIgnoreCase(email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "This email already has an account");
        }
        u.setUsername(email);
        u.setEmail(email);
        apply(u, r);
        audit.log("STAFF_UPDATED", "User", id, "Updated staff " + u.getUsername());
        return StaffResponse.from(u);
    }

    public StaffResponse setActive(Long id, boolean active) {
        User u = findStaff(id);
        if (u.getId().equals(SecurityUtils.currentUser().id())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own account");
        }
        u.setActive(active);
        audit.log("STAFF_STATUS_CHANGED", "User", id, u.getUsername() + (active ? " activated" : " deactivated"));
        return StaffResponse.from(u);
    }

    private User findStaff(Long id) {
        User u = users.findById(id).orElseThrow(() -> new NotFoundException("Staff not found"));
        if (u.getRole() != Role.STAFF) throw new NotFoundException("Staff not found");
        return u;
    }

    private void apply(User u, StaffRequest r) {
        u.setFullName(r.fullName().trim());
        u.setPhone(r.phone() == null || r.phone().isBlank() ? null : r.phone());
        u.setPosition(r.position());
        u.setJoiningDate(r.joiningDate());
        u.setSalary(r.salary());
    }
}
