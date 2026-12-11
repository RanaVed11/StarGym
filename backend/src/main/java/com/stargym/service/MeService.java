package com.stargym.service;

import com.stargym.dto.MeDtos.*;
import com.stargym.dto.MembershipDtos.AssignRequest;
import com.stargym.dto.MembershipDtos.MembershipResponse;
import com.stargym.dto.MembershipDtos.RenewRequest;
import com.stargym.dto.PaymentDtos.PaymentResponse;
import com.stargym.dto.PublicDtos.GymInfo;
import com.stargym.dto.TrainerDtos.TrainerResponse;
import com.stargym.entity.*;
import com.stargym.exception.BusinessException;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.*;
import com.stargym.security.SecurityUtils;
import com.stargym.util.DateUtil;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Member self-service. Every method starts from me(), which comes from the JWT, never from a request parameter. */
@Service
@Transactional
public class MeService {
    private final MemberRepository members;
    private final MembershipRepository memberships;
    private final PaymentRepository payments;
    private final AttendanceRepository attendance;
    private final TrainerRepository trainers;
    private final MembershipService membershipService;
    private final NotificationService notifications;
    private final SettingsService settings;
    private final GatewayService gateway;
    private final ReceiptPdfService pdf;
    private final AuditService audit;

    public MeService(MemberRepository members, MembershipRepository memberships, PaymentRepository payments,
                     AttendanceRepository attendance, TrainerRepository trainers, MembershipService membershipService,
                     NotificationService notifications, SettingsService settings, GatewayService gateway,
                     ReceiptPdfService pdf, AuditService audit) {
        this.members = members;
        this.memberships = memberships;
        this.payments = payments;
        this.attendance = attendance;
        this.trainers = trainers;
        this.membershipService = membershipService;
        this.notifications = notifications;
        this.settings = settings;
        this.gateway = gateway;
        this.pdf = pdf;
        this.audit = audit;
    }

    public Member me() {
        Long uid = SecurityUtils.currentUser().id();
        return members.findByUserId(uid).orElseThrow(() -> new NotFoundException("Member profile not found"));
    }

    @Transactional(readOnly = true)
    public MeDashboard dashboard() {
        Member m = me();
        LocalDate today = DateUtil.today();
        List<Membership> list = memberships.findByMemberIdOrderByStartDateDesc(m.getId());
        Membership current = list.stream()
                .filter(x -> x.getStatus() == MembershipStatus.ACTIVE && !x.getStartDate().isAfter(today) && !x.getEndDate().isBefore(today))
                .findFirst()
                .or(() -> list.stream().filter(x -> x.getStatus() == MembershipStatus.PENDING_PAYMENT).findFirst())
                .or(() -> list.stream().filter(x -> x.getStatus() != MembershipStatus.CANCELLED).findFirst())
                .orElse(null);
        GymSettings g = settings.get();
        return new MeDashboard(
                profile(m),
                current == null ? null : MembershipResponse.from(current, today),
                list.stream().map(x -> MembershipResponse.from(x, today)).toList(),
                payments.findTop50ByMemberIdOrderByPaidAtDesc(m.getId()).stream().map(PaymentResponse::from).toList(),
                attendance.findTop100ByMemberIdOrderByCheckInAtDesc(m.getId()).stream().map(MeAttendance::from).toList(),
                notifications.unreadForMember(m.getId()).count(),
                new GymInfo(g.getGymName(), g.getContactPhone(), g.getContactEmail(), g.getAddress()),
                g.getUpiQrFile() != null,
                gateway.configured());
    }

    public MeProfile updateProfile(ProfileUpdate r) {
        Member m = me();
        m.setDateOfBirth(r.dateOfBirth());
        m.setGender(blank(r.gender()));
        m.setAddress(blank(r.address()));
        m.setEmergencyContact(blank(r.emergencyContact()));
        return profile(m);
    }

    /** Creates a membership waiting for payment. The member then pays cash at reception or scans the gym QR. */
    public MembershipResponse chooseMembership(PlanChoice r) {
        Member m = me();
        LocalDate today = DateUtil.today();
        for (Membership x : memberships.findByMemberIdOrderByStartDateDesc(m.getId())) {
            if (x.getStatus() == MembershipStatus.PENDING_PAYMENT) {
                throw new BusinessException(HttpStatus.CONFLICT, "You already have a membership waiting for payment. Pay it first.");
            }
            if (x.getStatus() == MembershipStatus.ACTIVE && !x.getEndDate().isBefore(today)) {
                throw new BusinessException(HttpStatus.CONFLICT, "You already have an active membership. Use Renew instead.");
            }
        }
        MembershipResponse ms = membershipService.assign(new AssignRequest(m.getId(), r.planId(), null));
        String opt = r.payOption() == null || r.payOption().isBlank() ? "CASH" : r.payOption();
        notifications.create("PLAN_REQUEST", "Member chose a plan",
                m.getFullName() + " (" + m.getMemberCode() + ") chose " + ms.planName() + " and will pay by "
                        + (opt.equals("QR") ? "QR/UPI" : "cash") + ". Verify the payment, then confirm it.",
                "Membership", ms.id(), null);
        return ms;
    }

    public MembershipResponse renew(Long membershipId, RenewChoice r) {
        Member m = me();
        Membership old = memberships.findById(membershipId).orElseThrow(() -> new NotFoundException("Membership not found"));
        if (!old.getMember().getId().equals(m.getId())) throw new NotFoundException("Membership not found");
        MembershipResponse ms = membershipService.renew(membershipId, new RenewRequest(r == null ? null : r.planId()));
        notifications.create("RENEWAL_REQUEST", "Member requested renewal",
                m.getFullName() + " (" + m.getMemberCode() + ") renewed online: " + ms.planName() + ". Waiting for payment.",
                "Membership", ms.id(), null);
        return ms;
    }

    public GatewayService.OrderResponse createGatewayOrder(Long membershipId) {
        return gateway.createOrder(membershipId, me().getId());
    }

    public void requestTrainer() {
        Member m = me();
        if (m.getTrainerId() != null) throw new BusinessException(HttpStatus.CONFLICT, "You already have a trainer assigned");
        m.setPersonalTrainerRequired(true);
        notifications.create("TRAINER_REQUEST", "Personal trainer requested",
                m.getFullName() + " (" + m.getMemberCode() + ") wants a personal trainer.", "Member", m.getId(), null);
        audit.log("TRAINER_REQUESTED", "Member", m.getMemberCode(), "Member requested a personal trainer");
    }

    @Transactional(readOnly = true)
    public byte[] receiptPdf(Long paymentId) { return pdf.forMember(paymentId, me().getId()); }

    private MeProfile profile(Member m) {
        TrainerResponse t = m.getTrainerId() == null ? null : trainers.findById(m.getTrainerId()).map(TrainerResponse::from).orElse(null);
        return MeProfile.from(m, t);
    }

    private static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
