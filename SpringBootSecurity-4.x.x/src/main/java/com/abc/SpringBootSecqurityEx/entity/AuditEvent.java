package com.abc.SpringBootSecqurityEx.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity
@Table(name = "audit_event", indexes = {
        @Index(name = "idx_audit_time", columnList = "occurred_at"),
        @Index(name = "idx_audit_actor_time", columnList = "actor, occurred_at"),
        @Index(name = "idx_audit_entity", columnList = "entity_type, entity_id")
})
public class AuditEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100) private String actor;
    @Column(length = 100) private String role;
    @Column(nullable = false, length = 10) private String action;
    @Column(name = "entity_type", nullable = false, length = 120) private String entityType;
    @Column(name = "entity_id", length = 100) private String entityId;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;
    @Column(name = "request_id", length = 100) private String requestId;
    @Column(name = "ip_address", length = 64) private String ipAddress;
    @Column(length = 2000) private String summary;
    @Column(name = "http_status", nullable = false) private int httpStatus;
}
