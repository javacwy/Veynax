package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.EngineeringDtos;
import com.abc.SpringBootSecqurityEx.entity.BomRow;
import com.abc.SpringBootSecqurityEx.entity.Part;
import com.abc.SpringBootSecqurityEx.entity.VehicleModel;
import com.abc.SpringBootSecqurityEx.repository.BomRowRepository;
import com.abc.SpringBootSecqurityEx.repository.PartRepository;
import com.abc.SpringBootSecqurityEx.repository.VehicleModelRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class BomService {
    private final BomRowRepository repository;
    private final PartRepository parts;
    private final VehicleModelRepository models;

    public BomService(BomRowRepository repository, PartRepository parts, VehicleModelRepository models) {
        this.repository = repository;
        this.parts = parts;
        this.models = models;
    }

    @Transactional(readOnly = true)
    public List<EngineeringDtos.BomRowResponse> findByParent(String parentCode) {
        return rowsForParent(parentCode).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public EngineeringDtos.BomRowResponse findById(Long id) { return toResponse(getOrThrow(id)); }

    @Transactional
    public EngineeringDtos.BomRowResponse create(EngineeringDtos.BomRowRequest req) {
        Parent parent = resolveParent(req.parentPartCode());
        Part component = resolvePart(req.componentPartCode());
        validate(req, parent.code(), component.getPartCode(), null);
        BomRow row = BomRow.builder().parentPart(parent.part()).parentVehicleModel(parent.model())
                .componentPart(component).quantity(req.quantity())
                .scrapFactor(req.scrapFactor() != null ? req.scrapFactor() : BigDecimal.ZERO)
                .optional(req.optional() != null && req.optional())
                .level(req.level() != null ? req.level() : 1)
                .effectiveFrom(req.effectiveFrom()).effectiveTo(req.effectiveTo()).remark(req.remark()).build();
        return toResponse(repository.save(row));
    }

    @Transactional
    public EngineeringDtos.BomRowResponse update(Long id, EngineeringDtos.BomRowRequest req) {
        BomRow row = getOrThrow(id);
        Parent parent = resolveParent(req.parentPartCode());
        Part component = resolvePart(req.componentPartCode());
        validate(req, parent.code(), component.getPartCode(), id);
        row.setParentPart(parent.part());
        row.setParentVehicleModel(parent.model());
        row.setComponentPart(component);
        row.setQuantity(req.quantity());
        if (req.scrapFactor() != null) row.setScrapFactor(req.scrapFactor());
        if (req.optional() != null) row.setOptional(req.optional());
        if (req.level() != null) row.setLevel(req.level());
        row.setEffectiveFrom(req.effectiveFrom());
        row.setEffectiveTo(req.effectiveTo());
        row.setRemark(req.remark());
        return toResponse(repository.save(row));
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) throw new EntityNotFoundException("BOM row not found: " + id);
        repository.deleteById(id);
    }

    private BomRow getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("BOM row not found: " + id));
    }

    private void validate(EngineeringDtos.BomRowRequest req, String parent, String component, Long excludedId) {
        if (req.effectiveFrom() != null && req.effectiveTo() != null
                && req.effectiveTo().isBefore(req.effectiveFrom())) {
            throw new IllegalArgumentException("BOM effectiveTo must be on or after effectiveFrom");
        }
        if (parent.equalsIgnoreCase(component)) {
            throw new IllegalStateException("Circular BOM not allowed: parent cannot equal component.");
        }
        for (BomRow existing : rowsForParent(parent)) {
            if (!existing.getComponentPart().getPartCode().equalsIgnoreCase(component)
                    || (excludedId != null && excludedId.equals(existing.getId()))) continue;
            if (rangesOverlap(req.effectiveFrom(), req.effectiveTo(), existing.getEffectiveFrom(), existing.getEffectiveTo())) {
                throw new IllegalStateException("BOM component already has an overlapping effectivity range: " + parent + " / " + component);
            }
        }
        if (wouldCreateCycle(parent, component, excludedId, new HashSet<>())) {
            throw new IllegalStateException("Circular BOM not allowed: adding " + parent + " / " + component + " creates a cycle.");
        }
    }

    private List<BomRow> rowsForParent(String code) {
        Part part = parts.findByPartCodeIgnoreCase(code.trim()).orElse(null);
        if (part != null) return repository.findByParentPartId(part.getId());
        VehicleModel model = models.findByModelCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new EntityNotFoundException("BOM parent Part or vehicle model not found: " + code));
        return repository.findByParentModelCode(model.getModelCode());
    }

    private Parent resolveParent(String code) {
        String normalized = code.trim();
        Part part = parts.findByPartCodeIgnoreCase(normalized).orElse(null);
        if (part != null) return new Parent(part, null, part.getPartCode());
        VehicleModel model = models.findByModelCodeIgnoreCase(normalized)
                .orElseThrow(() -> new EntityNotFoundException("BOM parent Part or vehicle model not found: " + code));
        return new Parent(null, model, model.getModelCode());
    }

    private Part resolvePart(String code) {
        return parts.findByPartCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new EntityNotFoundException("Component Part not found: " + code));
    }

    private boolean rangesOverlap(LocalDate fromA, LocalDate toA, LocalDate fromB, LocalDate toB) {
        LocalDate startA = fromA == null ? LocalDate.MIN : fromA;
        LocalDate endA = toA == null ? LocalDate.MAX : toA;
        LocalDate startB = fromB == null ? LocalDate.MIN : fromB;
        LocalDate endB = toB == null ? LocalDate.MAX : toB;
        return !startA.isAfter(endB) && !startB.isAfter(endA);
    }

    private boolean wouldCreateCycle(String target, String current, Long excludedId, Set<String> visited) {
        if (target.equalsIgnoreCase(current)) return true;
        if (!visited.add(current.toUpperCase(Locale.ROOT))) return false;
        for (BomRow row : rowsForParent(current)) {
            if (excludedId != null && excludedId.equals(row.getId())) continue;
            if (wouldCreateCycle(target, row.getComponentPart().getPartCode(), excludedId, visited)) return true;
        }
        return false;
    }

    private EngineeringDtos.BomRowResponse toResponse(BomRow row) {
        String parentCode = row.getParentPart() != null
                ? row.getParentPart().getPartCode() : row.getParentVehicleModel().getModelCode();
        return new EngineeringDtos.BomRowResponse(row.getId(), parentCode, row.getComponentPart().getPartCode(),
                row.getQuantity(), row.getScrapFactor(), row.isOptional(), row.getLevel(),
                row.getEffectiveFrom(), row.getEffectiveTo(), row.getRemark(), row.getCreatedAt(), row.getUpdatedAt(),
                row.getParentPart() == null ? null : row.getParentPart().getId(),
                row.getParentVehicleModel() == null ? null : row.getParentVehicleModel().getId(),
                row.getComponentPart().getId());
    }

    private record Parent(Part part, VehicleModel model, String code) {}
}
