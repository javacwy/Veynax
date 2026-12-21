package com.abc.SpringBootSecqurityEx.entity;

import jakarta.persistence.*;
import lombok.*;

/** Per-user notification preferences (defaults when no row exists). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "notification_preference")
public class NotificationPreference extends BaseEntity {
    @Id
    @Column(name = "user_name", length = 100)
    private String userName;

    @Column(nullable = false)
    @Builder.Default
    private boolean procurementEnabled = true;

    @Column(nullable = false)
    @Builder.Default
    private boolean approvalEnabled = true;

    @Column(nullable = false)
    @Builder.Default
    private boolean purchaseOrderEnabled = true;

    @Column(nullable = false)
    @Builder.Default
    private boolean deliveryEnabled = true;

    @Column(nullable = false)
    @Builder.Default
    private boolean pushEnabled = false;
}
