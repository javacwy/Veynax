package com.abc.SpringBootSecqurityEx.entity;


import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "bom_row", uniqueConstraints = {
        @UniqueConstraint(name = "uk_bom_part_parent_component", columnNames = {"parent_part_id", "component_part_id", "effective_from"}),
        @UniqueConstraint(name = "uk_bom_model_parent_component", columnNames = {"parent_model_id", "component_part_id", "effective_from"})
}, indexes = {
        @Index(name = "idx_bom_component_part", columnList = "component_part_id")
})
@Check(constraints = "(parent_part_id is not null and parent_model_id is null) or (parent_part_id is null and parent_model_id is not null)")
public class BomRow extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_part_id", foreignKey = @ForeignKey(name = "fk_bom_parent_part"))
    private Part parentPart;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_model_id", foreignKey = @ForeignKey(name = "fk_bom_parent_model"))
    private VehicleModel parentVehicleModel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "component_part_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_bom_component_part"))
    private Part componentPart;

    @Column(nullable = false, precision = 18, scale = 4)
    @Builder.Default
    private BigDecimal quantity = BigDecimal.ONE;

    @Column(name = "scrap_factor", precision = 5, scale = 4)
    @Builder.Default
    private BigDecimal scrapFactor = BigDecimal.ZERO;

    @Column(name = "is_optional", nullable = false)
    @Builder.Default
    private boolean optional = false;

    @Column(nullable = false)
    @Builder.Default
    private Integer level = 1;

    @Column(name = "effective_from")
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(length = 500)
    private String remark;
}
