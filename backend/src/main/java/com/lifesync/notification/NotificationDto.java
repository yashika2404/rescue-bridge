package com.lifesync.notification;

import java.time.Instant;

public record NotificationDto(
        Long id,
        String title,
        String message,
        NotificationType type,
        String referenceType,
        Long referenceId,
        String actionUrl,
        boolean read,
        Instant createdAt
) {
    public static NotificationDto from(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getTitle(),
                n.getMessage(),
                n.getType(),
                n.getReferenceType(),
                n.getReferenceId(),
                n.getActionUrl(),
                n.isRead(),
                n.getCreatedAt()
        );
    }
}
