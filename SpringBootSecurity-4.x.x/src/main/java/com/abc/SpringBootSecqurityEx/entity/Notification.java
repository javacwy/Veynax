package com.abc.SpringBootSecqurityEx.entity;

import com.abc.SpringBootSecqurityEx.enums.NotificationReferenceType;
import com.abc.SpringBootSecqurityEx.enums.NotificationType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** Persistent in-app notification for one recipient. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "notification",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_notification_event_key", columnNames = "event_key")
        },
        indexes = {
                @Index(name = "idx_notification_recipient", columnList = "recipient_user_name"),
                @Index(name = "idx_notification_read", columnList = "is_read"),
                @Index(name = "idx_notification_created", columnList = "created_at")
        })
public class Notification extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_user_name", nullable = false,
            foreignKey = @ForeignKey(name = "fk_notification_recipient"))
    private User recipient;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 500)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 30)
    private NotificationType notificationType;

    @Enumerated(EnumType.STRING)
    @Column(name = "reference_type", length = 30)
    private NotificationReferenceType referenceType;

    @Column(name = "reference_id")
    private Long referenceId;

    @Column(name = "is_read", nullable = false)
    @Builder.Default
    private boolean read = false;

    @Column(name = "read_at")
    private Instant readAt;

    /** Deterministic key that prevents duplicate notifications on retries. */
    @Column(name = "event_key", nullable = false, length = 150)
    private String eventKey;
}
