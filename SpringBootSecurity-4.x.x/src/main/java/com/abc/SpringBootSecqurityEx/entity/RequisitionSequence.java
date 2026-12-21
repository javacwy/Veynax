package com.abc.SpringBootSecqurityEx.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Single-row counter used to generate requisition numbers.
 *
 * The row is locked with a pessimistic write lock inside the creating
 * transaction, so concurrent requests receive unique numbers.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "requisition_sequence")
public class RequisitionSequence {
    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id;

    @Column(nullable = false)
    private long nextValue;
}
