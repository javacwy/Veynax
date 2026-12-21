package com.abc.SpringBootSecqurityEx.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "purchase_requisition_item", indexes = {
        @Index(name = "idx_pr_item_requisition", columnList = "requisition_id"),
        @Index(name = "idx_pr_item_part", columnList = "part_id")
})
public class PurchaseRequisitionItem extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requisition_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_pr_item_requisition"))
    private PurchaseRequisition requisition;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "part_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_pr_item_part"))
    private Part part;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(name = "unit_of_measurement", nullable = false, length = 10)
    private String unitOfMeasurement;

    @Column(name = "estimated_unit_price", precision = 18, scale = 4)
    private BigDecimal estimatedUnitPrice;

    @Column(length = 300)
    private String remarks;

    public BigDecimal estimatedLineTotal() {
        if (estimatedUnitPrice == null || quantity == null) {
            return null;
        }
        return estimatedUnitPrice.multiply(quantity);
    }
}
