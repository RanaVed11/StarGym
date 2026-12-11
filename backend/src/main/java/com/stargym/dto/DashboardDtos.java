package com.stargym.dto;

import com.stargym.entity.AuditLog;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class DashboardDtos {
    private DashboardDtos() {}

    public record OwnerStats(long totalMembers, long activeMembers, long inactiveMembers, long expiredMemberships,
                             long todaysAttendance, BigDecimal monthlyRevenue, BigDecimal totalRevenue,
                             BigDecimal pendingPayments, long expiringSoon, long totalStaff, long newRegistrations) {}

    public record StaffStats(long todaysCheckIns, long activeMembers, long newMembersToday, long expiringSoon,
                             long pendingPayments, long currentOccupancy) {}

    public record AuditResponse(Long id, Long userId, String username, String role, String action, String entity,
                                String entityId, String details, String ipAddress, LocalDateTime createdAt) {
        public static AuditResponse from(AuditLog a) {
            return new AuditResponse(a.getId(), a.getUserId(), a.getUsername(), a.getRole(), a.getAction(),
                    a.getEntity(), a.getEntityId(), a.getDetails(), a.getIpAddress(), a.getCreatedAt());
        }
    }
}
