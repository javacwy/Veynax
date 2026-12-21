package com.abc.SpringBootSecqurityEx.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity
@Table(name = "ppe_check", indexes = @Index(name = "idx_ppe_area_time", columnList = "area, checked_at"))
public class PpeCheck extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150) private String area;
    @Column(name = "required_ppe", nullable = false, length = 1000) private String requiredPpe;
    @Column(name = "compliance_percent", nullable = false, precision = 5, scale = 2) private BigDecimal compliancePercent;
    @Column(name = "checked_at", nullable = false) private Instant checkedAt;
    @Column(name = "checked_by", nullable = false, length = 120) private String checkedBy;
}
