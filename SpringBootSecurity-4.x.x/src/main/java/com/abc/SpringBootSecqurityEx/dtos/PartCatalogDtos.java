package com.abc.SpringBootSecqurityEx.dtos;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class PartCatalogDtos {
    private PartCatalogDtos() {}

    public record Summary(Long id, String partCode, String name, String category, String categoryPrefix,
                          String sourceType, String typeCode, String typeName, String specSummary, String status, String revision, String uom) {}
    public record Overview(long total,long active,long inactive,long engine,long brake,long other) {}
    public record Attribute(String key, String label, Object value, String unit, String group, int displayOrder) {}
    public record Technical(Long partId, String category, String type, String specSummary, List<Attribute> attributes) {}
    public record Compatibility(Long id, Long partId, Long vehicleModelId, String modelCode, String modelName,
                                String brand, String modelYear, String generation, String grade, String engineNote,
                                LocalDate effectiveFrom, LocalDate effectiveTo) {}
    public record Supplier(Long id, Long partId, Long supplierId, String supplierCode, String company, String status,
                           String supplierPartNumber, String manufacturer, String currency, Integer leadTimeDays,
                           BigDecimal moq, boolean preferred) {}
    public record Inventory(Long id, Long partId, String warehouse, String location, String lotNumber,
                            String serialNumber, BigDecimal onHand, BigDecimal reserved, BigDecimal available,
                            String status) {}
    public record BomLine(Long id, Long partId, String relation, Long relatedPartId, Long relatedModelId,
                          String relatedCode, String relatedName, BigDecimal quantity, BigDecimal scrapFactor, boolean optional,
                          Integer level, LocalDate effectiveFrom, LocalDate effectiveTo, String remark) {}
    public record BomUsage(Long partId, List<BomLine> components, List<BomLine> usedIn) {}
    public record Change(Long id, Long partId, String changedBy, Instant changedAt, String field,
                         String oldValue, String newValue) {}
}
