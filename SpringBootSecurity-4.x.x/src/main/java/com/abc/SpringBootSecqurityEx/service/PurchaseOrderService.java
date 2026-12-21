package com.abc.SpringBootSecqurityEx.service;


import com.abc.SpringBootSecqurityEx.dtos.SupplyChainDtos;
import com.abc.SpringBootSecqurityEx.dtos.InventoryDtos;
import com.abc.SpringBootSecqurityEx.entity.PurchaseOrder;
import com.abc.SpringBootSecqurityEx.entity.PurchaseOrderItem;
import com.abc.SpringBootSecqurityEx.enums.NotificationReferenceType;
import com.abc.SpringBootSecqurityEx.enums.NotificationType;
import com.abc.SpringBootSecqurityEx.events.NotificationEvent;
import com.abc.SpringBootSecqurityEx.repository.PurchaseOrderRepository;
import com.abc.SpringBootSecqurityEx.repository.PartRepository;
import com.abc.SpringBootSecqurityEx.repository.SupplierRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
public class PurchaseOrderService {

    // Spec: no arbitrary status changes — only these transitions allowed.
    private static final Map<String, Set<String>> ALLOWED_TRANSITIONS = Map.of(
            "DRAFT",     Set.of("SUBMITTED", "CANCELLED"),
            "SUBMITTED", Set.of("APPROVED", "CANCELLED"),
            "APPROVED",  Set.of("ISSUED", "CANCELLED"),
            "ISSUED",    Set.of("RECEIVED"),
            "RECEIVED",  Set.of("CLOSED"),
            "CANCELLED", Set.of(),
            "CLOSED",    Set.of()
    );

    private final PurchaseOrderRepository repository;
    private final InventoryService inventoryService;
    private final SupplierRepository supplierRepository;
    private final PartRepository partRepository;
    private final ApplicationEventPublisher eventPublisher;

    public PurchaseOrderService(PurchaseOrderRepository repository, InventoryService inventoryService,
                                SupplierRepository supplierRepository, PartRepository partRepository,
                                ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.inventoryService = inventoryService;
        this.supplierRepository = supplierRepository;
        this.partRepository = partRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public Page<SupplyChainDtos.PurchaseOrderResponse> findAll(Pageable pageable) {
        return findAll(pageable, null, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public Page<SupplyChainDtos.PurchaseOrderResponse> findAll(
            Pageable pageable, String search, String status, String supplierCode,
            LocalDate from, LocalDate to) {
        final String term = search == null || search.isBlank()
                ? null : search.trim().toLowerCase();
        final String statusFilter = status == null || status.isBlank()
                ? null : status.trim().toUpperCase();
        final String supplierFilter = supplierCode == null || supplierCode.isBlank()
                ? null : supplierCode.trim();
        final Instant fromInstant = from == null ? null
                : from.atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        final Instant toInstant = to == null ? null
                : to.plusDays(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant();

        org.springframework.data.jpa.domain.Specification<PurchaseOrder> specification =
                (root, query, builder) -> {
                    List<jakarta.persistence.criteria.Predicate> predicates =
                            new java.util.ArrayList<>();
                    if (term != null) {
                        String like = "%" + term + "%";
                        predicates.add(builder.or(
                                builder.like(builder.lower(root.get("poNumber")), like),
                                builder.like(builder.lower(root.get("supplierCode")), like)));
                    }
                    if (statusFilter != null) {
                        predicates.add(builder.equal(root.get("status"), statusFilter));
                    }
                    if (supplierFilter != null) {
                        predicates.add(builder.equal(builder.lower(root.get("supplierCode")),
                                supplierFilter.toLowerCase()));
                    }
                    if (fromInstant != null) {
                        predicates.add(builder.greaterThanOrEqualTo(
                                root.get("createdAt"), fromInstant));
                    }
                    if (toInstant != null) {
                        predicates.add(builder.lessThan(root.get("createdAt"), toInstant));
                    }
                    return builder.and(predicates.toArray(
                            new jakarta.persistence.criteria.Predicate[0]));
                };
        return repository.findAll(specification, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public SupplyChainDtos.PurchaseOrderResponse findById(Long id) { return toResponse(getOrThrow(id)); }

    @Transactional
    public SupplyChainDtos.PurchaseOrderResponse create(SupplyChainDtos.PurchaseOrderRequest req) {
        validateReferences(req);
        if (repository.existsByPoNumber(req.poNumber())) {
            throw new IllegalStateException("PO number already exists: " + req.poNumber());
        }
        PurchaseOrder po = PurchaseOrder.builder()
                .poNumber(req.poNumber()).supplierCode(req.supplierCode()).orderDate(req.orderDate())
                .currency(req.currency() != null ? req.currency() : "USD")
                .requestedBy(req.requestedBy()).notes(req.notes()).status("DRAFT")
                .build();
        req.items().forEach(item -> po.addItem(PurchaseOrderItem.builder()
                .part(resolvePart(item.partCode())).description(item.description())
                .quantity(item.quantity()).unitPrice(item.unitPrice()).build()));
        PurchaseOrder saved = repository.save(po);
        eventPublisher.publishEvent(NotificationEvent.forRoles(
                java.util.Set.of(com.abc.SpringBootSecqurityEx.enums.ERole.PURCHASE_OFFICER,
                        com.abc.SpringBootSecqurityEx.enums.ERole.MANAGER,
                        com.abc.SpringBootSecqurityEx.enums.ERole.FACTORY_ADMIN,
                        com.abc.SpringBootSecqurityEx.enums.ERole.SUPER_ADMIN),
                NotificationType.PURCHASE_ORDER, "Purchase order created",
                saved.getPoNumber() + " was created"
                        + (saved.getRequestedBy() == null ? "."
                        : " by " + saved.getRequestedBy() + "."),
                NotificationReferenceType.PURCHASE_ORDER, saved.getId(),
                "PO_CREATED:" + saved.getId()));
        return toResponse(saved);
    }

    @Transactional
    public SupplyChainDtos.PurchaseOrderResponse update(Long id, SupplyChainDtos.PurchaseOrderRequest req) {
        validateReferences(req);
        PurchaseOrder po = getOrThrow(id);
        if (!"DRAFT".equals(po.getStatus())) {
            throw new IllegalStateException("Only DRAFT purchase orders can be edited. Current status: " + po.getStatus());
        }
        po.setSupplierCode(req.supplierCode());
        po.setOrderDate(req.orderDate());
        if (req.currency() != null) po.setCurrency(req.currency());
        po.setRequestedBy(req.requestedBy());
        po.setNotes(req.notes());
        po.getItems().clear();
        req.items().forEach(item -> po.addItem(PurchaseOrderItem.builder()
                .part(resolvePart(item.partCode())).description(item.description())
                .quantity(item.quantity()).unitPrice(item.unitPrice()).build()));
        return toResponse(repository.save(po));
    }

    @Transactional
    public SupplyChainDtos.PurchaseOrderResponse transition(Long id, SupplyChainDtos.StatusTransitionRequest req) {
        PurchaseOrder po = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException("Purchase order not found: " + id));
        String target = req.targetStatus().toUpperCase();
        if ("RECEIVED".equals(target)) {
            throw new IllegalStateException("Use the receive action so inventory is updated with the purchase order.");
        }
        Set<String> allowed = ALLOWED_TRANSITIONS.getOrDefault(po.getStatus(), Set.of());
        if (!allowed.contains(target)) {
            throw new IllegalStateException("Invalid status transition: " + po.getStatus() + " → " + target
                    + ". Allowed: " + allowed);
        }
        po.setStatus(target);
        if ("APPROVED".equals(target)) po.setApprovedBy(currentActor());
        PurchaseOrder saved = repository.save(po);
        if ("SUBMITTED".equals(target)) {
            eventPublisher.publishEvent(NotificationEvent.forRoles(
                    java.util.Set.of(com.abc.SpringBootSecqurityEx.enums.ERole.MANAGER,
                            com.abc.SpringBootSecqurityEx.enums.ERole.FACTORY_ADMIN,
                            com.abc.SpringBootSecqurityEx.enums.ERole.SUPER_ADMIN),
                    NotificationType.APPROVAL, "Purchase order submitted",
                    saved.getPoNumber() + " is awaiting approval.",
                    NotificationReferenceType.PURCHASE_ORDER, saved.getId(),
                    "PO_" + target + ":" + saved.getId()));
        } else if (saved.getRequestedBy() != null) {
            eventPublisher.publishEvent(NotificationEvent.forUser(
                    saved.getRequestedBy(), NotificationType.PURCHASE_ORDER,
                    "Purchase order " + target.toLowerCase(),
                    saved.getPoNumber() + " is now " + target + ".",
                    NotificationReferenceType.PURCHASE_ORDER, saved.getId(),
                    "PO_" + target + ":" + saved.getId()));
        }
        return toResponse(saved);
    }

    @Transactional
    public SupplyChainDtos.PurchaseOrderResponse receive(Long id, SupplyChainDtos.ReceiveRequest request) {
        PurchaseOrder po = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new EntityNotFoundException("Purchase order not found: " + id));
        if (!"ISSUED".equals(po.getStatus())) {
            throw new IllegalStateException("Only ISSUED purchase orders can be received. Current: " + po.getStatus());
        }
        for (PurchaseOrderItem item : po.getItems()) {
            if (item.getPart() == null) {
                throw new IllegalStateException("Purchase order item is missing a part code.");
            }
            inventoryService.adjust(new InventoryDtos.StockAdjustRequest(
                    item.getPart().getPartCode(), request.warehouse(), null, BigDecimal.valueOf(item.getQuantity()),
                    "RECEIPT", "PO", po.getPoNumber(), request.remark()));
        }
        po.setStatus("RECEIVED");
        PurchaseOrder saved = repository.save(po);
        if (saved.getRequestedBy() != null) {
            eventPublisher.publishEvent(NotificationEvent.forUser(
                    saved.getRequestedBy(), NotificationType.PURCHASE_ORDER,
                    "Purchase order received",
                    saved.getPoNumber() + " was received into inventory.",
                    NotificationReferenceType.PURCHASE_ORDER, saved.getId(),
                    "PO_RECEIVED:" + saved.getId()));
        }
        return toResponse(saved);
    }

    private String currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())
                ? authentication.getName() : "system";
    }

    private void validateReferences(SupplyChainDtos.PurchaseOrderRequest request) {
        var supplier = supplierRepository.findByCodeIgnoreCase(request.supplierCode().trim())
                .orElseThrow(() -> new EntityNotFoundException("Supplier not found: " + request.supplierCode()));
        if (!"ACTIVE".equalsIgnoreCase(supplier.getStatus())) {
            throw new IllegalStateException("Purchase orders cannot be placed with a " + supplier.getStatus() + " supplier.");
        }
        for (SupplyChainDtos.PoItemRequest item : request.items()) {
            resolvePart(item.partCode());
        }
    }

    @Transactional
    public void delete(Long id) {
        PurchaseOrder po = getOrThrow(id);
        if (!"DRAFT".equals(po.getStatus()) && !"CANCELLED".equals(po.getStatus())) {
            throw new IllegalStateException("Only DRAFT or CANCELLED purchase orders can be deleted. Current: " + po.getStatus());
        }
        repository.deleteById(id);
    }

    private PurchaseOrder getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Purchase order not found: " + id));
    }

    private SupplyChainDtos.PurchaseOrderResponse toResponse(PurchaseOrder po) {
        List<SupplyChainDtos.PoItemResponse> items = po.getItems().stream()
                .map(i -> new SupplyChainDtos.PoItemResponse(i.getId(), i.getPart().getPartCode(), i.getDescription(), i.getQuantity(),
                        i.getUnitPrice(), i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())), i.getPart().getId()))
                .toList();
        return new SupplyChainDtos.PurchaseOrderResponse(po.getId(), po.getPoNumber(), po.getSupplierCode(), po.getOrderDate(),
                po.getStatus(), po.getTotalAmount(), po.getCurrency(), po.getRequestedBy(), po.getApprovedBy(),
                po.getNotes(), items, po.getCreatedAt(), po.getUpdatedAt(),
                po.getPurchaseRequisition() == null ? null
                        : po.getPurchaseRequisition().getRequisitionNumber());
    }

    private com.abc.SpringBootSecqurityEx.entity.Part resolvePart(String partCode) {
        String normalized = partCode == null ? "" : partCode.trim();
        return partRepository.findByPartCodeIgnoreCase(normalized)
                .orElseThrow(() -> new EntityNotFoundException("Part not found: " + normalized));
    }
}
