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
@Table(name = "production_telemetry_event", indexes = {
        @Index(name = "idx_telemetry_line_time", columnList = "line_code, occurred_at"),
        @Index(name = "idx_telemetry_source_time", columnList = "source_id, occurred_at")
})
public class ProductionTelemetryEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_id", nullable = false, length = 100)
    private String sourceId;

    @Column(name = "line_code", nullable = false, length = 30)
    private String lineCode;

    @Column(name = "work_center", length = 60)
    private String workCenter;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "cycle_time_sec")
    private Integer cycleTimeSec;

    @Column(name = "output_count")
    private Integer outputCount;

    @Column(name = "downtime_reason", length = 500)
    private String downtimeReason;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;
}
