package com.stargym.service;

import com.stargym.dto.CommonDtos.PageResponse;
import com.stargym.dto.TrainerDtos.*;
import com.stargym.entity.Member;
import com.stargym.entity.Trainer;
import com.stargym.exception.BusinessException;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.MemberRepository;
import com.stargym.repository.TrainerRepository;
import com.stargym.security.SecurityUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TrainerService {
    private final TrainerRepository trainers;
    private final MemberRepository members;
    private final SettingsService settings;
    private final NotificationService notifications;
    private final AuditService audit;

    public TrainerService(TrainerRepository trainers, MemberRepository members, SettingsService settings,
                          NotificationService notifications, AuditService audit) {
        this.trainers = trainers;
        this.members = members;
        this.settings = settings;
        this.notifications = notifications;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<TrainerResponse> list() { return trainers.findAllByOrderByFullNameAsc().stream().map(TrainerResponse::from).toList(); }

    public TrainerResponse create(TrainerRequest r) {
        Trainer t = new Trainer();
        apply(t, r);
        t = trainers.save(t);
        audit.log("TRAINER_CREATED", "Trainer", t.getId(), "Added trainer " + t.getFullName());
        return TrainerResponse.from(t);
    }

    public TrainerResponse update(Long id, TrainerRequest r) {
        Trainer t = find(id);
        apply(t, r);
        audit.log("TRAINER_UPDATED", "Trainer", id, "Updated trainer " + t.getFullName());
        return TrainerResponse.from(t);
    }

    public TrainerResponse setActive(Long id, boolean active) {
        Trainer t = find(id);
        t.setActive(active);
        audit.log("TRAINER_STATUS_CHANGED", "Trainer", id, t.getFullName() + (active ? " activated" : " deactivated"));
        return TrainerResponse.from(t);
    }

    /** Members who said YES to "Do you need a Personal Trainer?" and have none assigned yet. */
    @Transactional(readOnly = true)
    public PageResponse<TrainerRequestItem> requests(int page, int size) {
        var p = members.findByPersonalTrainerRequiredTrueAndTrainerIdIsNull(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
        return PageResponse.of(p, TrainerRequestItem::from);
    }

    /** Owner always; staff only when the owner has switched on "staff can assign trainers". */
    public void assign(Long memberId, Long trainerId) {
        if (!SecurityUtils.isOwner() && !settings.get().isStaffCanAssignTrainer()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Only the owner can assign trainers");
        }
        Member m = members.findById(memberId).orElseThrow(() -> new NotFoundException("Member not found"));
        Trainer t = find(trainerId);
        if (!t.isActive() || !t.isAvailable()) throw new BusinessException(HttpStatus.CONFLICT, "This trainer is not available");
        m.setTrainerId(t.getId());
        m.setPersonalTrainerRequired(true);
        audit.log("TRAINER_ASSIGNED", "Member", m.getMemberCode(), "Assigned trainer " + t.getFullName());
        notifications.createForMember(m.getId(), "TRAINER_ASSIGNED", "Your personal trainer",
                t.getFullName() + (t.getPhone() == null ? "" : " (" + t.getPhone() + ")") + " is now your trainer.", null);
    }

    public Trainer find(Long id) { return trainers.findById(id).orElseThrow(() -> new NotFoundException("Trainer not found")); }

    private void apply(Trainer t, TrainerRequest r) {
        t.setFullName(r.fullName().trim());
        t.setPhone(r.phone() == null || r.phone().isBlank() ? null : r.phone());
        t.setEmail(r.email() == null || r.email().isBlank() ? null : r.email().trim());
        t.setSpecialization(r.specialization() == null || r.specialization().isBlank() ? null : r.specialization().trim());
        if (r.available() != null) t.setAvailable(r.available());
    }
}
