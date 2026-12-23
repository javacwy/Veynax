package com.abc.SpringBootSecqurityEx.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity
@Table(name = "approval_request", indexes = {
        @Index(name = "idx_approval_status_created", columnList = "status, requested_at"),
        @Index(name = "idx_approval_entity", columnList = "entity_type, entity_id")
})
public class ApprovalRequest extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 40) private String type;
    @Column(name = "entity_type", nullable = false, length = 60) private String entityType;
    @Column(name = "entity_id", nullable = false, length = 100) private String entityId;
    @Column(nullable = false, length = 200) private String title;
    @Column(length = 2000) private String detail;
    @Column(name = "required_role", length = 40) private String requiredRole;
    @Column(nullable = false, length = 10) private String priority;
    @Column(name = "requested_by", nullable = false, length = 100) private String requestedBy;
    @Column(name = "requested_at", nullable = false) private Instant requestedAt;
    @Column(nullable = false, length = 20) @Builder.Default private String status = "PENDING";
    @Column(name = "decided_by", length = 100) private String decidedBy;
    @Column(name = "decided_at") private Instant decidedAt;
    @Column(name = "decision_note", length = 1000) private String decisionNote;
}
