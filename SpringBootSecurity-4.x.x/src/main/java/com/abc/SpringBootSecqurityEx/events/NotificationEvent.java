package com.abc.SpringBootSecqurityEx.events;

import com.abc.SpringBootSecqurityEx.enums.ERole;
import com.abc.SpringBootSecqurityEx.enums.NotificationReferenceType;
import com.abc.SpringBootSecqurityEx.enums.NotificationType;

import java.util.Set;

/**
 * Internal application event published after a successful business
 * operation. Handled after commit, so notifications never describe a
 * rolled-back transaction.
 */
public record NotificationEvent(
        String recipientUserName,
        Set<ERole> recipientRoles,
        NotificationType type,
        String title,
        String message,
        NotificationReferenceType referenceType,
        Long referenceId,
        String eventKey) {

    public static NotificationEvent forUser(
            String recipientUserName, NotificationType type, String title,
            String message, NotificationReferenceType referenceType,
            Long referenceId, String eventKey) {
        return new NotificationEvent(recipientUserName, null, type, title,
                message, referenceType, referenceId, eventKey);
    }

    public static NotificationEvent forRoles(
            Set<ERole> recipientRoles, NotificationType type, String title,
            String message, NotificationReferenceType referenceType,
            Long referenceId, String eventKey) {
        return new NotificationEvent(null, recipientRoles, type, title,
                message, referenceType, referenceId, eventKey);
    }
}
