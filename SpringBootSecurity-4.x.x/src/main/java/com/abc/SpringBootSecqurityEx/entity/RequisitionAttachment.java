package com.abc.SpringBootSecqurityEx.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "requisition_attachment", indexes = {
        @Index(name = "idx_req_attachment_requisition", columnList = "requisition_id")
})
public class RequisitionAttachment extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requisition_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_req_attachment_requisition"))
    private PurchaseRequisition requisition;

    /** Original client filename - display only, never used for storage paths. */
    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    /** Server-generated UUID filename inside the configured storage root. */
    @Column(name = "stored_name", nullable = false, unique = true, length = 255)
    private String storedName;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "uploaded_by", nullable = false, length = 100)
    private String uploadedBy;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt;
}
