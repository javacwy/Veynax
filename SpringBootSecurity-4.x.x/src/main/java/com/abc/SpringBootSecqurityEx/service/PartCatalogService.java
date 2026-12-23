package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.PartCatalogDtos;
import com.abc.SpringBootSecqurityEx.entity.BomRow;
import com.abc.SpringBootSecqurityEx.entity.Part;
import com.abc.SpringBootSecqurityEx.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.*;

@Service
public class PartCatalogService {
    private final PartRepository parts;
    private final AttributeDefinitionRepository definitions;
    private final PartCompatibilityRepository compatibility;
    private final PartSupplierRepository suppliers;
    private final InventoryItemRepository inventory;
    private final BomRowRepository bom;
    private final PartChangeLogRepository changes;

    public PartCatalogService(PartRepository parts, AttributeDefinitionRepository definitions,
                              PartCompatibilityRepository compatibility, PartSupplierRepository suppliers,
                              InventoryItemRepository inventory, BomRowRepository bom, PartChangeLogRepository changes) {
        this.parts = parts; this.definitions = definitions; this.compatibility = compatibility;
        this.suppliers = suppliers; this.inventory = inventory; this.bom = bom; this.changes = changes;
    }

    @Transactional(readOnly = true)
    public Page<PartCatalogDtos.Summary> list(String search, String category, String status, Pageable pageable) {
        return parts.catalogSearch(normalize(search), normalize(category), normalize(status), pageable).map(p ->
                new PartCatalogDtos.Summary(p.getId(), p.getPartCode(), p.getName(),
                        p.getPartCategory() == null ? "Unclassified" : p.getPartCategory().getName(),
                        p.getPartCategory() == null ? null : p.getPartCategory().getPrefix(),
                        p.getSourceType(),
                        p.getPartType() == null ? null : p.getPartType().getCode(),
                        p.getPartType() == null ? null : p.getPartType().getName(), p.getSpecSummary(), p.getStatus(), p.getRevision(), p.getUom()));
    }

    @Transactional(readOnly = true)
    public PartCatalogDtos.Overview overview() {
        long total = parts.count();
        long active = parts.countByStatusIgnoreCase("ACTIVE");
        long engine = parts.countByPartCategory_NameIgnoreCase("Engine");
        long brake = parts.countByPartCategory_NameIgnoreCase("Brake");
        return new PartCatalogDtos.Overview(total, active, parts.countInactive(), engine, brake,
                Math.max(0, total - engine - brake));
    }

    @Transactional(readOnly = true)
    public PartCatalogDtos.Technical technical(Long partId) {
        Part p = getPart(partId);
        Map<String, Object> values = p.getAttributesJson() == null ? Map.of() : p.getAttributesJson();
        List<PartCatalogDtos.Attribute> attrs = new ArrayList<>();
        if (p.getPartCategory() != null) {
            for (var d : definitions.findByCategoryIdOrderByDisplayOrderAsc(p.getPartCategory().getId())) {
                if (values.containsKey(d.getKey())) attrs.add(new PartCatalogDtos.Attribute(d.getKey(), d.getLabel(), values.get(d.getKey()), d.getUnit(), d.getGroup(), d.getDisplayOrder()));
            }
        }
        Set<String> known = new HashSet<>(); attrs.forEach(a -> known.add(a.key()));
        values.forEach((key, value) -> { if (!known.contains(key)) attrs.add(new PartCatalogDtos.Attribute(key, key, value, null, null, Integer.MAX_VALUE)); });
        return new PartCatalogDtos.Technical(p.getId(), p.getPartCategory() == null ? "Unclassified" : p.getPartCategory().getName(),
                p.getPartType() == null ? null : p.getPartType().getName(), p.getSpecSummary(), List.copyOf(attrs));
    }

    @Transactional(readOnly = true)
    public List<PartCatalogDtos.Compatibility> compatibility(Long partId) {
        getPart(partId);
        return compatibility.findByPart_IdOrderByModelYearDescIdAsc(partId).stream().map(c -> {
            var m = c.getVehicleModel();
            return new PartCatalogDtos.Compatibility(c.getId(), partId, m.getId(), m.getModelCode(), m.getModelName(), m.getBrand(), c.getModelYear(), c.getGeneration(), c.getGrade(), c.getEngineNote(), c.getEffectiveFrom(), c.getEffectiveTo());
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<PartCatalogDtos.Supplier> suppliers(Long partId) {
        getPart(partId);
        return suppliers.findByPart_IdOrderByPreferredDescIdAsc(partId).stream().map(s -> new PartCatalogDtos.Supplier(
                s.getId(), partId, s.getSupplier().getId(), s.getSupplier().getCode(), s.getSupplier().getCompany(), s.getSupplier().getStatus(),
                s.getSupplierPartNumber(), s.getManufacturer(), s.getCurrency(), s.getLeadTimeDays(), s.getMoq(), s.isPreferred())).toList();
    }

    @Transactional(readOnly = true)
    public List<PartCatalogDtos.Inventory> inventory(Long partId) {
        getPart(partId);
        return inventory.findByPart_Id(partId).stream().map(i -> new PartCatalogDtos.Inventory(i.getId(), partId, i.getWarehouse(), i.getLocation(), i.getLotNumber(), i.getSerialNumber(), i.getOnHand(), i.getReserved(), i.getOnHand().subtract(i.getReserved()), i.getStatus())).toList();
    }

    @Transactional(readOnly = true)
    public PartCatalogDtos.BomUsage bom(Long partId) {
        Part p = getPart(partId);
        List<PartCatalogDtos.BomLine> components = bom.findByParentPartId(partId).stream().map(r -> line(partId, "COMPONENT", r.getComponentPart(), r)).toList();
        List<PartCatalogDtos.BomLine> usedIn = bom.findByComponentPart_Id(partId).stream().map(r -> {
            if (r.getParentPart() != null) return line(partId, "USED_IN", r.getParentPart(), r);
            var model = r.getParentVehicleModel();
            return new PartCatalogDtos.BomLine(r.getId(), partId, "USED_IN_MODEL", null, model.getId(), model.getModelCode(), model.getModelName(), r.getQuantity(), r.getScrapFactor(), r.isOptional(), r.getLevel(), r.getEffectiveFrom(), r.getEffectiveTo(), r.getRemark());
        }).toList();
        return new PartCatalogDtos.BomUsage(p.getId(), components, usedIn);
    }

    @Transactional(readOnly = true)
    public List<PartCatalogDtos.Change> history(Long partId) {
        getPart(partId);
        return changes.findByPartIdOrderByChangedAtDesc(partId).stream().map(c -> new PartCatalogDtos.Change(c.getId(), partId, c.getChangedBy(), c.getChangedAt(), c.getField(), c.getOldValue(), c.getNewValue())).toList();
    }

    private PartCatalogDtos.BomLine line(Long partId, String relation, Part related, BomRow row) {
        return new PartCatalogDtos.BomLine(row.getId(), partId, relation, related.getId(), null, related.getPartCode(), related.getName(), row.getQuantity(), row.getScrapFactor(), row.isOptional(), row.getLevel(), row.getEffectiveFrom(), row.getEffectiveTo(), row.getRemark());
    }
    private Part getPart(Long id) { return parts.findById(id).orElseThrow(() -> new EntityNotFoundException("Part not found: " + id)); }
    private String normalize(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
