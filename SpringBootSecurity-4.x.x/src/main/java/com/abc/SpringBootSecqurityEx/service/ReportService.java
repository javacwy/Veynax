package com.abc.SpringBootSecqurityEx.service;


import com.abc.SpringBootSecqurityEx.entity.GeneratedReport;
import com.abc.SpringBootSecqurityEx.entity.InventoryItem;
import com.abc.SpringBootSecqurityEx.repository.InventoryItemRepository;
import com.abc.SpringBootSecqurityEx.repository.GeneratedReportRepository;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;

@Service
public class ReportService {

    private final GeneratedReportRepository reportRepository;
    private final InventoryItemRepository inventoryItemRepository;

    public ReportService(GeneratedReportRepository reportRepository, InventoryItemRepository inventoryItemRepository) {
        this.reportRepository = reportRepository;
        this.inventoryItemRepository = inventoryItemRepository;
    }

    @Transactional(readOnly = true)
    public Page<GeneratedReport> history(Pageable pageable) {
        return reportRepository.findAll(pageable);
    }

    // Spec §33: JasperReports PDF generation, audit-logged, parameterized.
    @Transactional
    public byte[] generateVinReport(String vin, String model, String buildDate, String qualityStatus, String generatedBy) throws JRException {
        throw new UnsupportedOperationException(
                "VIN genealogy report requires a persisted vehicle genealogy record; a certificate cannot be generated from caller-supplied fields.");
    }

    @Transactional
    public byte[] generateInventoryStockReport(String warehouse, String status, String generatedBy) throws JRException {
        String warehouseFilter = normalizeFilter(warehouse);
        String statusFilter = normalizeFilter(status);
        List<InventoryItem> items = inventoryItemRepository.findAll(Sort.by(Sort.Direction.ASC, "part.partCode", "warehouse", "location"))
                .stream()
                .filter(item -> warehouseFilter == null || warehouseFilter.equalsIgnoreCase(item.getWarehouse()))
                .filter(item -> statusFilter == null || statusFilter.equalsIgnoreCase(item.getStatus()))
                .toList();

        BigDecimal onHandTotal = BigDecimal.ZERO;
        BigDecimal reservedTotal = BigDecimal.ZERO;
        BigDecimal availableTotal = BigDecimal.ZERO;
        List<Map<String, ?>> rows = new ArrayList<>();
        for (InventoryItem item : items) {
            BigDecimal onHand = Objects.requireNonNullElse(item.getOnHand(), BigDecimal.ZERO);
            BigDecimal reserved = Objects.requireNonNullElse(item.getReserved(), BigDecimal.ZERO);
            BigDecimal available = onHand.subtract(reserved);
            onHandTotal = onHandTotal.add(onHand);
            reservedTotal = reservedTotal.add(reserved);
            availableTotal = availableTotal.add(available);
            Map<String, Object> row = new HashMap<>();
            row.put("partCode", item.getPart().getPartCode());
            row.put("partName", item.getPart().getName());
            row.put("warehouse", item.getWarehouse());
            row.put("location", Objects.toString(item.getLocation(), "—"));
            row.put("lotNumber", Objects.toString(item.getLotNumber(), "—"));
            row.put("onHand", onHand);
            row.put("reserved", reserved);
            row.put("available", available);
            row.put("status", item.getStatus());
            rows.add(row);
        }

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("REPORT_TITLE", "Inventory Stock Report");
        parameters.put("GENERATED_AT", LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")));
        parameters.put("WAREHOUSE_FILTER", warehouseFilter == null ? "All warehouses" : warehouseFilter);
        parameters.put("STATUS_FILTER", statusFilter == null ? "All statuses" : statusFilter);
        parameters.put("ROW_COUNT", items.size());
        parameters.put("PART_COUNT", items.stream().map(item -> item.getPart().getPartCode()).distinct().count());
        parameters.put("ON_HAND_TOTAL", onHandTotal);
        parameters.put("RESERVED_TOTAL", reservedTotal);
        parameters.put("AVAILABLE_TOTAL", availableTotal);

        byte[] pdf;
        try (InputStream template = new ClassPathResource("reports/inventory-stock.jrxml").getInputStream()) {
            JasperReport report = JasperCompileManager.compileReport(template);
            JasperPrint filled = JasperFillManager.fillReport(report, parameters, new JRMapCollectionDataSource(rows));
            pdf = JasperExportManager.exportReportToPdf(filled);
        } catch (IOException exception) {
            throw new JRException("Inventory stock report template could not be loaded.", exception);
        }

        reportRepository.save(GeneratedReport.builder()
                .reportKey("INVENTORY_STOCK")
                .reportName("Inventory Stock Report")
                .format("PDF")
                .parameters("warehouse=" + Objects.toString(warehouseFilter, "ALL") + ";status=" + Objects.toString(statusFilter, "ALL"))
                .generatedBy(generatedBy)
                .fileSizeBytes((long) pdf.length)
                .build());
        return pdf;
    }

    private String normalizeFilter(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
