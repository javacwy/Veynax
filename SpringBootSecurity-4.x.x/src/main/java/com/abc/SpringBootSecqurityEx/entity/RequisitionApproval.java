package com.abc.SpringBootSecqurityEx.entity;

import com.abc.SpringBootSecqurityEx.enums.ApprovalAction;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "requisition_approval", indexes = {
        @Index(name = "idx_req_approval_requisition", columnList = "requisition_id")
})
public class RequisitionApproval extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requisition_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_req_approval_requisition"))
    private PurchaseRequisition requisition;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "approver_user_name", nullable = false,
            foreignKey = @ForeignKey(name = "fk_req_approval_approver"))
    private User approver;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApprovalAction action;

    @Column(length = 500)
    private String comments;

    @Column(name = "action_date", nullable = false)
    private Instant actionDate;
}
