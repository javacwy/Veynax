package com.abc.SpringBootSecqurityEx.dtos;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class OperationalApiDtos {
    private OperationalApiDtos() {}

    public record TelemetryEventRequest(
            @NotBlank @Size(max = 100) String sourceId,
            @NotBlank @Size(max = 30) String lineCode,
            @Size(max = 60) String workCenter,
            @NotBlank @Size(max = 40) String eventType,
            @NotNull Instant occurredAt,
            @PositiveOrZero Integer cycleTimeSec,
            @PositiveOrZero Integer outputCount,
            @Size(max = 500) String downtimeReason) {}
    public record TelemetryEventResponse(
            Long id, String sourceId, String lineCode, String workCenter, String eventType,
            Instant occurredAt, Integer cycleTimeSec, Integer outputCount, String downtimeReason, Instant receivedAt) {}

    public record SafetyIncidentRequest(
            @NotBlank @Size(max = 30) String type,
            @NotBlank @Size(max = 20) String severity,
            @NotBlank @Size(max = 150) String location,
            @NotBlank @Size(max = 2000) String description,
            @NotNull Instant occurredAt) {}
    public record PpeCheckRequest(
            @NotBlank @Size(max = 150) String area,
            @NotBlank @Size(max = 1000) String requiredPpe,
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal compliancePercent,
            @NotNull Instant checkedAt) {}

    public record ApprovalRequestCreate(
            @NotBlank @Pattern(regexp = "PO|ECR|QUALITY_RELEASE|VEHICLE_RELEASE|MAINTENANCE") String type,
            @NotBlank @Size(max = 60) String entityType,
            @NotBlank @Size(max = 100) String entityId,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 2000) String detail,
            @NotBlank @Pattern(regexp = "HIGH|MEDIUM|LOW") String priority) {}
    public record ApprovalDecisionRequest(
            @NotBlank @Pattern(regexp = "APPROVE|REJECT") String decision,
            @Size(max = 1000) String decisionNote) {}
    public record DashboardApprovalDecision(@Size(max = 1000) String comment) {}
    public record DashboardApproval(Long id, String type, String reference, String title,
            String requesterDisplayName, Instant createdAt, long ageHours, boolean canDecide) {}
    public record DashboardApprovals(Instant generatedAt, java.util.List<DashboardApproval> items, long pendingCount) {}
    public record ApprovalResponse(
            Long id, String type, String entityType, String entityId, String title, String detail,
            String priority, String requestedBy, Instant requestedAt, String status,
            String decidedBy, Instant decidedAt, String decisionNote) {}

    public record AuditEventResponse(
            Long id, String actor, String role, String action, String entityType, String entityId,
            Instant occurredAt, String requestId, String ipAddress, String summary, int httpStatus) {}
    public record VinSearchResponse(
            String vin, String modelCode, String salesOrderNumber, String orderStatus, String paymentStatus) {}
}
