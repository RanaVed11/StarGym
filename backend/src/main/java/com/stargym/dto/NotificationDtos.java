package com.stargym.dto;

import com.stargym.entity.Notification;

import java.time.LocalDateTime;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record NotificationResponse(Long id, String type, String title, String message, String relatedEntity,
                                       Long relatedId, boolean read, String deliveryStatus, LocalDateTime createdAt) {
        public static NotificationResponse from(Notification n) {
            return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.getRelatedEntity(),
                    n.getRelatedId(), n.isSeen(), n.getDeliveryStatus(), n.getCreatedAt());
        }
    }

    public record UnreadCount(long count) {}
}
