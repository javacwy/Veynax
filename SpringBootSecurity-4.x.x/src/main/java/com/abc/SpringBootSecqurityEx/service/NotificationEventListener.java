package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.entity.User;
import com.abc.SpringBootSecqurityEx.events.NotificationEvent;
import com.abc.SpringBootSecqurityEx.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Persists notification events only after the originating transaction
 * committed successfully.
 */
@Component
public class NotificationEventListener {
    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public NotificationEventListener(NotificationService notificationService,
                                     UserRepository userRepository) {
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(NotificationEvent event) {
        Set<User> recipients = new LinkedHashSet<>();
        if (event.recipientUserName() != null) {
            userRepository.findByUserName(event.recipientUserName())
                    .ifPresent(recipients::add);
        }
        if (event.recipientRoles() != null && !event.recipientRoles().isEmpty()) {
            recipients.addAll(
                    userRepository.findDistinctByRolesIn(event.recipientRoles()));
        }
        for (User recipient : recipients) {
            notificationService.createFor(recipient, event);
        }
    }
}
