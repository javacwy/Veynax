package com.abc.SpringBootSecqurityEx.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** A generated, immutable purchase order PDF version. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "purchase_order_document",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_pod_stored_name", columnNames = "stored_name"),
                @UniqueConstraint(name = "uk_pod_po_version", columnNames = {"purchase_order_id", "version"})
        },
        indexes = {
                @Index(name = "idx_pod_purchase_order", columnList = "purchase_order_id")
        })
public class PurchaseOrderDocument extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_pod_purchase_order"))
    private PurchaseOrder purchaseOrder;

    /** Client-facing filename. */
    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    /** Server-generated UUID filename inside the storage root. */
    @Column(name = "stored_name", nullable = false, length = 255)
    private String storedName;

    @Column(name = "content_type", nullable = false, length = 100)
    @Builder.Default
    private String contentType = "application/pdf";

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    /** Version per purchase order, starting at 1. */
    @Column(nullable = false)
    private int version;

    @Column(name = "generated_by", nullable = false, length = 100)
    private String generatedBy;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;
}
