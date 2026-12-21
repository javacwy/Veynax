package com.abc.SpringBootSecqurityEx.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class RequisitionDtos {
    private RequisitionDtos() {}

    public record RequisitionItemRequest(
            @NotBlank(message = "Part code is required") @Size(max = 40) String partCode,
            @NotNull(message = "Quantity is required")
            @DecimalMin(value = "0.0001", message = "Quantity must be positive")
            BigDecimal quantity,
            @DecimalMin(value = "0", message = "Estimated unit price cannot be negative")
            BigDecimal estimatedUnitPrice,
            @Size(max = 300) String remarks) {}

    public record RequisitionRequest(
            @NotBlank(message = "Title is required") @Size(max = 150) String title,
            @Size(max = 500) String description,
            @NotNull(message = "Department is required") Long departmentId,
            @NotNull(message = "Required delivery date is required")
            @FutureOrPresent(message = "Required delivery date cannot be in the past")
            LocalDate requiredDeliveryDate,
            @NotBlank(message = "Priority is required") String priority,
            @Size(max = 500) String remarks,
            @Pattern(regexp = "[A-Za-z]{3}", message = "Currency must be a 3-letter code")
            String currency,
            @NotEmpty(message = "At least one item is required") @Size(max = 50)
            List<@Valid RequisitionItemRequest> items) {}

    public record DecisionRequest(@Size(max = 500) String comments) {}

    public record ConversionRequest(
            @NotBlank(message = "Supplier code is required") @Size(max = 30) String supplierCode,
            @NotBlank(message = "PO number is required") @Size(max = 30) String poNumber,
            @Size(max = 500) String notes) {}

    public record RequisitionItemResponse(
            Long id, Long partId, String partCode, String partName,
            String unitOfMeasurement, BigDecimal quantity,
            BigDecimal estimatedUnitPrice, BigDecimal estimatedLineTotal,
            String remarks) {}

    public record ApprovalResponse(
            Long id, String approver, String action, String comments,
            Instant actionDate) {}

    public record AttachmentResponse(
            Long id, String fileName, String contentType, long fileSize,
            String uploadedBy, Instant uploadedAt) {}

    public record RequisitionSummaryResponse(
            Long id, String requisitionNumber, String title, String requester,
            String requesterFullName, Long departmentId, String department,
            String priority, String status, LocalDate requiredDeliveryDate,
            int itemCount, BigDecimal estimatedTotalAmount, Instant submittedAt,
            Instant createdAt, Instant updatedAt) {}

    public record RequisitionDetailResponse(
            Long id, String requisitionNumber, String title, String description,
            String requester, String requesterFullName, Long departmentId,
            String department, String priority, String status,
            LocalDate requiredDeliveryDate, String remarks, Instant submittedAt,
            Instant createdAt, Instant updatedAt, BigDecimal estimatedTotalAmount,
            String currency,
            List<RequisitionItemResponse> items,
            List<ApprovalResponse> approvals,
            List<AttachmentResponse> attachments,
            Long convertedPurchaseOrderId, String convertedPoNumber) {}

    public record DepartmentResponse(
            Long id, String name, String code, String description,
            boolean active) {}

    public record DepartmentRequest(
            @NotBlank(message = "Department name is required") @Size(max = 60)
            String name,
            @NotBlank(message = "Department code is required") @Size(max = 30)
            String code,
            @Size(max = 255) String description,
            Boolean active) {}
}
