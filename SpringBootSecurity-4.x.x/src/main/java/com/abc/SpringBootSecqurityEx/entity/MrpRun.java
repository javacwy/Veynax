package com.abc.SpringBootSecqurityEx.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "mrp_run", indexes = {
        @Index(name = "idx_mrp_run_part", columnList = "part_id"),
        @Index(name = "idx_mrp_run_number_shortage", columnList = "run_number, net_shortage")
})
public class MrpRun extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_number", nullable = false, length = 30)
    private String runNumber;

    @Column(name = "plan_date", nullable = false)
    private LocalDate planDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "part_id", nullable = false, foreignKey = @ForeignKey(name = "fk_mrp_run_part"))
    private Part part;

    @Column(name = "gross_requirement", nullable = false, precision = 18, scale = 4)
    private BigDecimal grossRequirement;

    @Column(name = "on_hand", nullable = false, precision = 18, scale = 4)
    private BigDecimal onHand;

    @Column(name = "scheduled_receipts", nullable = false, precision = 18, scale = 4)
    private BigDecimal scheduledReceipts;

    @Column(name = "net_shortage", nullable = false, precision = 18, scale = 4)
    private BigDecimal netShortage;

    @Column(length = 20)
    @Builder.Default
    private String action = "NONE"; // NONE, ORDER, EXPEDITE
}
