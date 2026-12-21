package com.abc.SpringBootSecqurityEx.dtos;

import java.time.Instant;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record NotificationResponse(
            Long id, String title, String message, String notificationType,
            String referenceType, Long referenceId, boolean isRead,
            Instant createdAt, Instant readAt) {}

    public record UnreadCountResponse(long count) {}

    public record NotificationPreferenceRequest(
            Boolean procurementEnabled, Boolean approvalEnabled,
            Boolean purchaseOrderEnabled, Boolean deliveryEnabled,
            Boolean pushEnabled) {}

    public record NotificationPreferenceResponse(
            boolean procurementEnabled, boolean approvalEnabled,
            boolean purchaseOrderEnabled, boolean deliveryEnabled,
            boolean pushEnabled) {}
}
