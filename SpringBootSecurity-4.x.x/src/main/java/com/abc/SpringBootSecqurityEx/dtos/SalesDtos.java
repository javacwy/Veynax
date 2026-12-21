
package com.abc.SpringBootSecqurityEx.dtos;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class SalesDtos {

    private SalesDtos() {}

    // =========================
    // CUSTOMER
    // =========================

    public record CustomerRequest(
            @NotBlank
            @Size(max = 150)
            String name,

            @NotBlank
            @Email
            @Size(max = 254)
            String email,

            @Size(max = 30)
            String phone,

            @Size(max = 200)
            String address
    ) {}

    public record CustomerResponse(
            Long id,
            String name,
            String email,
            String phone,
            String address,
            Instant createdAt
    ) {}

    // =========================
    // DEALER
    // =========================

    public record DealerRequest(
            @NotBlank
            @Size(max = 30)
            String code,

            @NotBlank
            @Size(max = 150)
            String name,

            @Size(max = 100)
            String city,

            @Email
            @Size(max = 254)
            String contactEmail,

            String status
    ) {}

    public record DealerResponse(
            Long id,
            String code,
            String name,
            String city,
            String contactEmail,
            String status,
            Instant createdAt
    ) {}

    // =========================
    // SALES ORDER
    // =========================

    public record SalesOrderRequest(
            @NotBlank
            @Size(max = 30)
            String soNumber,

            @NotNull
            Long customerId,

            @Size(max = 30)
            String dealerCode,

            @NotBlank
            @Size(max = 40)
            String modelCode,

            @NotNull
            LocalDate orderDate,

            @NotNull
            @Min(1)
            Integer quantity,

            @NotNull
            @DecimalMin(value = "0.01")
            @Digits(integer = 16, fraction = 2)
            BigDecimal totalAmount,

            @NotBlank
            @Pattern(
                    regexp = "[A-Z]{3}",
                    message = "Currency must be a 3-letter uppercase ISO currency code"
            )
            String currency
    ) {}

    public record SalesOrderResponse(
            Long id,
            String soNumber,
            Long customerId,
            String dealerCode,
            String vin,
            String modelCode,
            LocalDate orderDate,
            Integer quantity,
            BigDecimal totalAmount,
            String currency,
            String status,
            String paymentStatus,
            LocalDateTime dispatchedAt,
            LocalDateTime deliveredAt,
            Instant createdAt,
            Instant updatedAt
    ) {}

    // =========================
    // SALES PAYMENT
    // =========================

    public record PaymentRequest(
            @NotNull
            @DecimalMin(value = "0.01")
            @Digits(integer = 16, fraction = 2)
            BigDecimal amount,

            @NotBlank
            @Size(max = 30)
            String method,

            @Size(max = 100)
            String reference
    ) {}

    public record PaymentResponse(
            Long id,
            Long salesOrderId,
            String soNumber,
            BigDecimal amount,
            String method,
            String reference,
            String status,
            Instant paidAt
    ) {}

    // =========================
    // VIN ALLOCATION
    // =========================

    public record AllocateRequest(
            @NotBlank
            @Size(max = 20)
            String vin
    ) {}

    // =========================
    // ORDER STATUS TRANSITION
    // =========================

    public record TransitionRequest(
            @NotBlank
            @Size(max = 20)
            String targetStatus
    ) {}

    // =========================
    // YARD MANAGEMENT
    // =========================

    public record YardSlotResponse(
            Long id,
            String rowCode,
            Integer slotNumber,
            String vin,
            String status
    ) {}
}
