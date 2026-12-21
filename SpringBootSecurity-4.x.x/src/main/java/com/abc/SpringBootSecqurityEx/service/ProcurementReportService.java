package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.SupplyChainDtos;
import com.abc.SpringBootSecqurityEx.repository.PurchaseOrderRepository;
import com.abc.SpringBootSecqurityEx.repository.PurchaseRequisitionRepository;
import com.abc.SpringBootSecqurityEx.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Procurement analytics aggregated by the database.
 *
 * Monetary values are always grouped by currency - different currencies are
 * never added together.
 */
@Service
@Transactional(readOnly = true)
public class ProcurementReportService {
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseRequisitionRepository requisitionRepository;
    private final SupplierRepository supplierRepository;

    public ProcurementReportService(
            PurchaseOrderRepository purchaseOrderRepository,
            PurchaseRequisitionRepository requisitionRepository,
            SupplierRepository supplierRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.requisitionRepository = requisitionRepository;
        this.supplierRepository = supplierRepository;
    }

    public SupplyChainDtos.ProcurementReportResponse generate(
            LocalDate from, LocalDate to, String supplierCode, String currency,
            String poStatus) {
        Instant fromInstant = from == null ? Instant.EPOCH
                : from.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant toInstant = to == null ? Instant.parse("9999-12-31T23:59:59Z")
                : to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        String supplier = supplierCode == null || supplierCode.isBlank()
                ? "" : supplierCode.trim();
        String currencyFilter = currency == null || currency.isBlank()
                ? "" : currency.trim();
        String status = poStatus == null || poStatus.isBlank()
                ? "" : poStatus.trim().toUpperCase();

        List<Object[]> poStatusRows = purchaseOrderRepository
                .reportCountByStatus(fromInstant, toInstant, supplier,
                        currencyFilter, status);
        Map<String, Long> poStatusCounts = new LinkedHashMap<>();
        for (Object[] row : poStatusRows) {
            poStatusCounts.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }
        long totalPurchaseOrders = purchaseOrderRepository
                .reportCount(fromInstant, toInstant, supplier, currencyFilter, status);
        long received = poStatusCounts.getOrDefault("RECEIVED", 0L)
                + poStatusCounts.getOrDefault("CLOSED", 0L);
        long closedOrCancelled = poStatusCounts.getOrDefault("CLOSED", 0L)
                + poStatusCounts.getOrDefault("CANCELLED", 0L);
        long outstanding = Math.max(0,
                totalPurchaseOrders - received - closedOrCancelled);

        List<Object[]> requisitionRows = requisitionRepository
                .reportCountByStatus(fromInstant, toInstant);
        Map<String, Long> requisitionCounts = new LinkedHashMap<>();
        long totalRequisitions = 0;
        for (Object[] row : requisitionRows) {
            long count = ((Number) row[1]).longValue();
            requisitionCounts.put(String.valueOf(row[0]), count);
            totalRequisitions += count;
        }

        return new SupplyChainDtos.ProcurementReportResponse(
                totalPurchaseOrders,
                totalRequisitions,
                requisitionCounts.getOrDefault("SUBMITTED", 0L)
                        + requisitionCounts.getOrDefault("UNDER_REVIEW", 0L),
                requisitionCounts.getOrDefault("APPROVED", 0L)
                        + requisitionCounts.getOrDefault("CONVERTED_TO_PO", 0L),
                requisitionCounts.getOrDefault("REJECTED", 0L),
                supplierRepository.countByStatusIgnoreCase("ACTIVE"),
                received,
                outstanding,
                metrics(purchaseOrderRepository.reportSumByCurrency(
                        fromInstant, toInstant, supplier, currencyFilter, status)),
                currencyMetrics(purchaseOrderRepository.reportMonthlySpending(
                        fromInstant, toInstant, supplier, currencyFilter, status)),
                currencyMetrics(purchaseOrderRepository.reportSumBySupplier(
                        fromInstant, toInstant, supplier, currencyFilter, status)),
                currencyMetrics(purchaseOrderRepository.reportSumByDepartment(
                        fromInstant, toInstant, supplier, currencyFilter, status)),
                metrics(requisitionRowsToPairs(requisitionCounts)),
                metrics(poStatusCounts.entrySet().stream()
                        .map(e -> new Object[]{e.getKey(), e.getValue()})
                        .toList()));
    }

    private static List<Object[]> requisitionRowsToPairs(Map<String, Long> counts) {
        List<Object[]> rows = new ArrayList<>();
        counts.forEach((key, value) -> rows.add(new Object[]{key, value}));
        return rows;
    }

    /** Money is labelled with its currency: `USD 2026-12`. */
    private static List<SupplyChainDtos.MetricValue> currencyMetrics(
            List<Object[]> rows) {
        List<SupplyChainDtos.MetricValue> result = new ArrayList<>();
        for (Object[] row : rows) {
            String first = String.valueOf(row[0]);
            String second = row.length > 2 ? String.valueOf(row[1]) : null;
            Object rawValue = row[row.length - 1];
            String label = second == null ? first : second + " " + first;
            result.add(new SupplyChainDtos.MetricValue(label,
                    rawValue instanceof BigDecimal value
                            ? value : BigDecimal.valueOf(((Number) rawValue).doubleValue())));
        }
        return result;
    }

    private static List<SupplyChainDtos.MetricValue> metrics(List<Object[]> rows) {
        List<SupplyChainDtos.MetricValue> result = new ArrayList<>();
        for (Object[] row : rows) {
            Object rawValue = row[1];
            result.add(new SupplyChainDtos.MetricValue(
                    String.valueOf(row[0]),
                    rawValue instanceof BigDecimal value
                            ? value
                            : BigDecimal.valueOf(((Number) rawValue).longValue())));
        }
        return result;
    }
}
