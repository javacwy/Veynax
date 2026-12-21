package com.abc.SpringBootSecqurityEx.service;


import com.abc.SpringBootSecqurityEx.dtos.MaintenanceDtos;
import com.abc.SpringBootSecqurityEx.dtos.ProductionDtos;
import com.abc.SpringBootSecqurityEx.entity.BomRow;
import com.abc.SpringBootSecqurityEx.entity.InventoryItem;
import com.abc.SpringBootSecqurityEx.entity.Part;
import com.abc.SpringBootSecqurityEx.entity.WorkOrder;
import com.abc.SpringBootSecqurityEx.entity.WorkOrderOperation;
import com.abc.SpringBootSecqurityEx.repository.BomRowRepository;
import com.abc.SpringBootSecqurityEx.repository.InventoryItemRepository;
import com.abc.SpringBootSecqurityEx.repository.WorkOrderOperationRepository;
import com.abc.SpringBootSecqurityEx.repository.WorkOrderRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class WorkOrderService {

    // Spec §43: no arbitrary status changes — only these transitions allowed.
    private static final Map<String, Set<String>> ALLOWED = Map.of(
            "DRAFT",       Set.of("RELEASED", "CANCELLED"),
            "RELEASED",    Set.of("IN_PROGRESS", "CANCELLED"),
            "IN_PROGRESS", Set.of("PAUSED", "COMPLETED"),
            "PAUSED",      Set.of("IN_PROGRESS", "CANCELLED"),
            "COMPLETED",   Set.of(),
            "CANCELLED",   Set.of()
    );


    private final WorkOrderRepository woRepository;
    private final WorkOrderOperationRepository opRepository;
    private final BomRowRepository bomRepository;
    private final InventoryItemRepository inventoryRepository;

    public WorkOrderService(WorkOrderRepository woRepository, WorkOrderOperationRepository opRepository,
                            BomRowRepository bomRepository, InventoryItemRepository inventoryRepository) {
        this.woRepository = woRepository;
        this.opRepository = opRepository;
        this.bomRepository = bomRepository;
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional(readOnly = true)
    public Page<ProductionDtos.WoResponse> findAll(Pageable pageable) {
        return woRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<ProductionDtos.WoResponse> activeOnLine(String lineCode) {
        return woRepository.findByLineCodeAndStatus(lineCode, "IN_PROGRESS").stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductionDtos.MaterialCheckResponse checkMaterials(String modelCode, int vehicleQuantity) {
        if (vehicleQuantity < 1) throw new IllegalArgumentException("Vehicle quantity must be at least one.");
        Map<Long, MaterialRequirement> requirements = new HashMap<>();
        expandBom(null, modelCode, BigDecimal.valueOf(vehicleQuantity), new HashSet<>(), requirements, LocalDate.now());
        List<ProductionDtos.MaterialLine> lines = requirements.values().stream()
                .sorted(java.util.Comparator.comparing(r -> r.part().getPartCode()))
                .map(requirement -> {
                    Part part = requirement.part();
                    BigDecimal available = inventoryRepository.findByPart_Id(part.getId()).stream()
                            .filter(item -> "AVAILABLE".equals(item.getStatus()))
                            .map(item -> item.getOnHand().subtract(item.getReserved()))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new ProductionDtos.MaterialLine(part.getPartCode(), requirement.quantity(), available,
                            available.compareTo(requirement.quantity()) >= 0, part.getId());
                }).toList();
        boolean sufficient = !lines.isEmpty() && lines.stream().allMatch(ProductionDtos.MaterialLine::sufficient);
        return new ProductionDtos.MaterialCheckResponse(modelCode, vehicleQuantity, sufficient, lines);
    }

    private void expandBom(Part parentPart, String rootModelCode, BigDecimal multiplier, Set<String> path,
                           Map<Long, MaterialRequirement> requirements, LocalDate effectiveDate) {
        String parentCode = parentPart == null ? rootModelCode : parentPart.getPartCode();
        if (!path.add(parentCode.toUpperCase(java.util.Locale.ROOT))) {
            throw new IllegalStateException("Circular BOM detected at part " + parentCode);
        }
        List<BomRow> directRows = parentPart == null
                ? bomRepository.findByParentModelCode(rootModelCode)
                : bomRepository.findByParentPartId(parentPart.getId());
        List<BomRow> rows = directRows.stream()
                .filter(row -> (row.getEffectiveFrom() == null || !row.getEffectiveFrom().isAfter(effectiveDate))
                        && (row.getEffectiveTo() == null || !row.getEffectiveTo().isBefore(effectiveDate)))
                .toList();
        for (BomRow row : rows) {
            if (row.isOptional()) continue;
            BigDecimal scrap = row.getScrapFactor() == null ? BigDecimal.ZERO : row.getScrapFactor();
            BigDecimal required = multiplier.multiply(row.getQuantity()).multiply(BigDecimal.ONE.add(scrap));
            Part component = row.getComponentPart();
            List<BomRow> children = bomRepository.findByParentPartId(component.getId()).stream()
                    .filter(child -> (child.getEffectiveFrom() == null || !child.getEffectiveFrom().isAfter(effectiveDate))
                            && (child.getEffectiveTo() == null || !child.getEffectiveTo().isBefore(effectiveDate)))
                    .toList();
            if (children.isEmpty()) {
                requirements.merge(component.getId(), new MaterialRequirement(component, required),
                        (left, right) -> new MaterialRequirement(left.part(), left.quantity().add(right.quantity())));
            } else {
                expandBom(component, null, required, new HashSet<>(path), requirements, effectiveDate);
            }
        }
    }

    private record MaterialRequirement(Part part, BigDecimal quantity) {}

    @Transactional
    public ProductionDtos.WoResponse create(ProductionDtos.WoRequest req) {
        if (woRepository.existsByWoNumber(req.woNumber())) {
            throw new IllegalStateException("Work order number already exists: " + req.woNumber());
        }
        ProductionDtos.MaterialCheckResponse materials = checkMaterials(req.modelCode(), req.targetQuantity());
        if (!materials.sufficient()) {
            throw new IllegalStateException(materials.materials().isEmpty()
                    ? "No bill of materials is configured for model " + req.modelCode()
                    : "Insufficient stock for one or more required parts.");
        }
        WorkOrder wo = WorkOrder.builder()
                .woNumber(req.woNumber()).planNumber(req.planNumber()).modelCode(req.modelCode())
                .lineCode(req.lineCode()).targetQuantity(req.targetQuantity())
                .producedQuantity(0).rejectedQuantity(0).status("DRAFT").build();
        wo = woRepository.save(wo);
        if (req.operations() != null) {
            for (ProductionDtos.WoOpRequest opReq : req.operations()) {
                opRepository.save(WorkOrderOperation.builder()
                        .woId(wo.getId()).operationNumber(opReq.operationNumber())
                        .operationName(opReq.operationName()).workCenter(opReq.workCenter()).status("PENDING").build());
            }
        }
        return toResponse(wo);
    }

    @Transactional
    public ProductionDtos.WoResponse transition(Long id, MaintenanceDtos.TransitionRequest req)
    {
        WorkOrder wo = woRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException("Work order not found: " + id));
        String target = req.targetStatus().toUpperCase();
        Set<String> allowed = ALLOWED.getOrDefault(wo.getStatus(), Set.of());
        if (!allowed.contains(target)) {
            throw new IllegalStateException("Invalid WO transition: " + wo.getStatus() + " → " + target
                    + ". Allowed: " + allowed);
        }
        LocalDateTime now = LocalDateTime.now();
        wo.setStatus(target);
        if ("RELEASED".equals(target)) wo.setReleasedAt(now);
        if ("IN_PROGRESS".equals(target) && wo.getStartedAt() == null) wo.setStartedAt(now);
        int produced = req.producedQuantity() != null ? req.producedQuantity() : wo.getProducedQuantity();
        int rejected = req.rejectedQuantity() != null ? req.rejectedQuantity() : wo.getRejectedQuantity();
        if (produced < 0 || rejected < 0 || produced + rejected > wo.getTargetQuantity()) {
            throw new IllegalArgumentException("Produced plus rejected quantity must be between zero and the work-order target.");
        }
        wo.setProducedQuantity(produced);
        wo.setRejectedQuantity(rejected);
        if ("COMPLETED".equals(target)) {
            if (produced + rejected == 0) {
                throw new IllegalStateException("Record completed or rejected units before completing the work order.");
            }
            wo.setCompletedAt(now);
            // VINs require the factory's assigned WMI and durable per-vehicle genealogy.
            // Do not fabricate VINs from an in-memory sequence.
        }
        return toResponse(woRepository.save(wo));
    }

    private ProductionDtos.WoResponse toResponse(WorkOrder wo) {
        List<ProductionDtos.WoOpResponse> ops = opRepository.findByWoIdOrderByOperationNumberAsc(wo.getId()).stream()
                .map(o -> new ProductionDtos.WoOpResponse(o.getId(), o.getOperationNumber(), o.getOperationName(), o.getWorkCenter(),
                        o.getStatus(), o.getOperatorName(), o.getStartedAt(), o.getCompletedAt()))
                .toList();
        return new ProductionDtos.WoResponse(wo.getId(), wo.getWoNumber(), wo.getPlanNumber(), wo.getModelCode(), wo.getLineCode(),
                wo.getTargetQuantity(), wo.getProducedQuantity(), wo.getRejectedQuantity(), wo.getStatus(),
                wo.getReleasedAt(), wo.getStartedAt(), wo.getCompletedAt(),
                wo.getGeneratedVinFrom(), wo.getGeneratedVinTo(), ops, wo.getCreatedAt());
    }
}
