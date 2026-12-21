package com.abc.SpringBootSecqurityEx.entity;

import com.abc.SpringBootSecqurityEx.enums.RequisitionPriority;
import com.abc.SpringBootSecqurityEx.enums.RequisitionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "purchase_requisition",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_pr_number", columnNames = "requisition_number")
        },
        indexes = {
                @Index(name = "idx_pr_requester", columnList = "requester_user_name"),
                @Index(name = "idx_pr_status", columnList = "status"),
                @Index(name = "idx_pr_department", columnList = "department_id")
        })
public class PurchaseRequisition extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "requisition_number", nullable = false, length = 24)
    private String requisitionNumber;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_user_name", nullable = false,
            foreignKey = @ForeignKey(name = "fk_pr_requester"))
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_pr_department"))
    private Department department;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private RequisitionPriority priority = RequisitionPriority.NORMAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private RequisitionStatus status = RequisitionStatus.DRAFT;

    @Column(name = "required_delivery_date", nullable = false)
    private LocalDate requiredDeliveryDate;

    @Column(length = 500)
    private String remarks;

    @Column(nullable = false, length = 3)
    @Builder.Default
    private String currency = "USD";

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @OneToMany(mappedBy = "requisition", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.LAZY)
    @Builder.Default
    private List<PurchaseRequisitionItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "requisition", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.LAZY)
    @Builder.Default
    private List<RequisitionApproval> approvals = new ArrayList<>();

    @OneToMany(mappedBy = "requisition", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.LAZY)
    @Builder.Default
    private List<RequisitionAttachment> attachments = new ArrayList<>();

    public void addItem(PurchaseRequisitionItem item) {
        item.setRequisition(this);
        this.items.add(item);
    }

    public void addApproval(RequisitionApproval approval) {
        approval.setRequisition(this);
        this.approvals.add(approval);
    }

    public BigDecimal estimatedTotalAmount() {
        return items.stream()
                .map(PurchaseRequisitionItem::estimatedLineTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
