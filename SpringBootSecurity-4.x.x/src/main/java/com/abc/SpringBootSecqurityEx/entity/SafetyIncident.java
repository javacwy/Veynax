package com.abc.SpringBootSecqurityEx.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity
@Table(name = "safety_incident", indexes = @Index(name = "idx_safety_incident_time", columnList = "occurred_at"))
public class SafetyIncident extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 30) private String type;
    @Column(nullable = false, length = 20) private String severity;
    @Column(nullable = false, length = 150) private String location;
    @Column(nullable = false, length = 2000) private String description;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;
    @Column(name = "reported_by", nullable = false, length = 120) private String reportedBy;
    @Column(nullable = false, length = 20) @Builder.Default private String status = "OPEN";
}
