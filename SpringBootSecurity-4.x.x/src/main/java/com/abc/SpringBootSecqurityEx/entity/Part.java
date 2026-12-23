package com.abc.SpringBootSecqurityEx.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.Map;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "part", uniqueConstraints = {
        @UniqueConstraint(name = "uk_part_code", columnNames = "part_code")
})
public class Part extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "part_code", nullable = false, length = 40)
    private String partCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, length = 10)
    private String uom;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String category = "PURCHASED"; // RAW, PURCHASED, SUBASSEMBLY, ASSEMBLY

    /** Historical procurement classification retained separately from the PartCategory relationship. */
    @Column(name = "source_type", length = 30)
    private String sourceType;

    @Column(name = "standard_cost", precision = 18, scale = 4)
    private BigDecimal standardCost;

    @Column(length = 10)
    private String revision;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private PartCategory partCategory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "type_id")
    private PartType partType;

    @Column(name = "legacy_code", length = 40)
    private String legacyCode;

    @Column(name = "oem_part_number", length = 100)
    private String oemPartNumber;

    @Column(length = 20)
    private String sourcing;

    @Column(name = "spec_summary", length = 1000)
    private String specSummary;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attributes_json", columnDefinition = "jsonb")
    private Map<String, Object> attributesJson;

    @Version
    @Column(nullable = true)
    private Long version;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "DRAFT"; // DRAFT, ACTIVE, OBSOLETE
}
