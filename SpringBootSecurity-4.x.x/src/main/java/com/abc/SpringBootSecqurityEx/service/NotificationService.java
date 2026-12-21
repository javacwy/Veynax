package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.NotificationDtos;
import com.abc.SpringBootSecqurityEx.entity.Notification;
import com.abc.SpringBootSecqurityEx.entity.NotificationPreference;
import com.abc.SpringBootSecqurityEx.entity.User;
import com.abc.SpringBootSecqurityEx.enums.NotificationType;
import com.abc.SpringBootSecqurityEx.events.NotificationEvent;
import com.abc.SpringBootSecqurityEx.repository.NotificationPreferenceRepository;
import com.abc.SpringBootSecqurityEx.repository.NotificationRepository;
import com.abc.SpringBootSecqurityEx.util.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationPreferenceRepository preferenceRepository) {
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
    }

    // ------------------------------------------------------------------
    // Queries (always scoped to the authenticated user)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<NotificationDtos.NotificationResponse> findAll(
            String userName, int page, int size, boolean unreadOnly) {
        Pageable pageable = PageRequest.of(
                Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<Notification> result = unreadOnly
                ? notificationRepository
                        .findByRecipientUserNameAndReadFalseOrderByCreatedAtDesc(
                                userName, pageable)
                : notificationRepository
                        .findByRecipientUserNameOrderByCreatedAtDesc(
                                userName, pageable);
        return result.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public long unreadCount(String userName) {
        return notificationRepository.countByRecipientUserNameAndReadFalse(userName);
    }

    @Transactional
    public NotificationDtos.NotificationResponse markRead(Long id, String userName) {
        Notification notification = notificationRepository
                .findByIdAndRecipientUserName(id, userName)
                .orElseThrow(() -> new NotFoundException(
                        "Notification not found: " + id));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }
        return toResponse(notification);
    }

    @Transactional
    public int markAllRead(String userName) {
        return notificationRepository.markAllRead(userName, Instant.now());
    }

    @Transactional
    public void delete(Long id, String userName) {
        Notification notification = notificationRepository
                .findByIdAndRecipientUserName(id, userName)
                .orElseThrow(() -> new NotFoundException(
                        "Notification not found: " + id));
        notificationRepository.delete(notification);
    }

    // ------------------------------------------------------------------
    // Preferences
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public NotificationDtos.NotificationPreferenceResponse getPreferences(
            String userName) {
        return toPreferenceResponse(
                preferenceRepository.findById(userName)
                        .orElseGet(() -> defaults(userName)));
    }

    @Transactional
    public NotificationDtos.NotificationPreferenceResponse updatePreferences(
            String userName, NotificationDtos.NotificationPreferenceRequest request) {
        NotificationPreference preference = preferenceRepository
                .findById(userName)
                .orElseGet(() -> defaults(userName));
        if (request.procurementEnabled() != null) {
            preference.setProcurementEnabled(request.procurementEnabled());
        }
        if (request.approvalEnabled() != null) {
            preference.setApprovalEnabled(request.approvalEnabled());
        }
        if (request.purchaseOrderEnabled() != null) {
            preference.setPurchaseOrderEnabled(request.purchaseOrderEnabled());
        }
        if (request.deliveryEnabled() != null) {
            preference.setDeliveryEnabled(request.deliveryEnabled());
        }
        if (request.pushEnabled() != null) {
            preference.setPushEnabled(request.pushEnabled());
        }
        return toPreferenceResponse(preferenceRepository.save(preference));
    }

    // ------------------------------------------------------------------
    // Event handling
    // ------------------------------------------------------------------

    /**
     * Persists one notification for one recipient, honouring preferences and
     * deterministic event keys. Runs inside the listener's own transaction.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void createFor(User recipient, NotificationEvent event) {
        NotificationPreference preference = preferenceRepository
                .findById(recipient.getUserName())
                .orElseGet(() -> defaults(recipient.getUserName()));
        if (!enabledFor(preference, event.type())) {
            return;
        }
        String eventKey = event.eventKey() + ":" + recipient.getUserName();
        if (notificationRepository.existsByEventKey(eventKey)) {
            return;
        }
        notificationRepository.save(Notification.builder()
                .recipient(recipient)
                .title(event.title())
                .message(event.message())
                .notificationType(event.type())
                .referenceType(event.referenceType())
                .referenceId(event.referenceId())
                .eventKey(eventKey)
                .build());
    }

    private static boolean enabledFor(
            NotificationPreference preference, NotificationType type) {
        return switch (type) {
            case REQUISITION -> preference.isProcurementEnabled();
            case APPROVAL -> preference.isApprovalEnabled();
            case PURCHASE_ORDER -> preference.isPurchaseOrderEnabled();
            case SUPPLIER -> preference.isDeliveryEnabled();
            case ADMINISTRATION -> true;
        };
    }

    private static NotificationPreference defaults(String userName) {
        return NotificationPreference.builder().userName(userName).build();
    }

    private NotificationDtos.NotificationResponse toResponse(
            Notification notification) {
        return new NotificationDtos.NotificationResponse(
                notification.getId(), notification.getTitle(),
                notification.getMessage(),
                notification.getNotificationType() == null ? null
                        : notification.getNotificationType().name(),
                notification.getReferenceType() == null ? null
                        : notification.getReferenceType().name(),
                notification.getReferenceId(), notification.isRead(),
                notification.getCreatedAt(), notification.getReadAt());
    }

    private NotificationDtos.NotificationPreferenceResponse toPreferenceResponse(
            NotificationPreference preference) {
        return new NotificationDtos.NotificationPreferenceResponse(
                preference.isProcurementEnabled(),
                preference.isApprovalEnabled(),
                preference.isPurchaseOrderEnabled(),
                preference.isDeliveryEnabled(),
                preference.isPushEnabled());
    }
}
