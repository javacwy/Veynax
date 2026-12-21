package com.abc.SpringBootSecqurityEx.service;


import com.abc.SpringBootSecqurityEx.dtos.SupplyChainDtos;
import com.abc.SpringBootSecqurityEx.entity.Supplier;
import com.abc.SpringBootSecqurityEx.enums.ERole;
import com.abc.SpringBootSecqurityEx.enums.NotificationReferenceType;
import com.abc.SpringBootSecqurityEx.enums.NotificationType;
import com.abc.SpringBootSecqurityEx.events.NotificationEvent;
import com.abc.SpringBootSecqurityEx.repository.SupplierRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupplierService {
    private final SupplierRepository repository;
    private final ApplicationEventPublisher eventPublisher;

    public SupplierService(SupplierRepository repository,
                           ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public Page<SupplyChainDtos.SupplierResponse> findAll(Pageable pageable) {
        return findAll(pageable, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public Page<SupplyChainDtos.SupplierResponse> findAll(
            Pageable pageable, String search, String status, String country,
            String category) {
        final String term = search == null || search.isBlank()
                ? null : search.trim().toLowerCase();
        final String statusFilter = status == null || status.isBlank()
                ? null : status.trim().toUpperCase();
        final String countryFilter = country == null || country.isBlank()
                ? null : country.trim();
        final String categoryFilter = category == null || category.isBlank()
                ? null : category.trim();
        org.springframework.data.jpa.domain.Specification<Supplier> specification =
                (root, query, builder) -> {
                    java.util.List<jakarta.persistence.criteria.Predicate> predicates =
                            new java.util.ArrayList<>();
                    if (term != null) {
                        String like = "%" + term + "%";
                        predicates.add(builder.or(
                                builder.like(builder.lower(root.get("code")), like),
                                builder.like(builder.lower(root.get("company")), like)));
                    }
                    if (statusFilter != null) {
                        predicates.add(builder.equal(builder.upper(root.get("status")),
                                statusFilter));
                    }
                    if (countryFilter != null) {
                        predicates.add(builder.equal(builder.lower(root.get("country")),
                                countryFilter.toLowerCase()));
                    }
                    if (categoryFilter != null) {
                        predicates.add(builder.equal(builder.lower(root.get("category")),
                                categoryFilter.toLowerCase()));
                    }
                    return builder.and(predicates.toArray(
                            new jakarta.persistence.criteria.Predicate[0]));
                };
        return repository.findAll(specification, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public SupplyChainDtos.SupplierResponse findById(Long id) { return toResponse(getOrThrow(id)); }

    @Transactional
    public SupplyChainDtos.SupplierResponse create(SupplyChainDtos.SupplierRequest req) {
        if (repository.existsByCode(req.code())) {
            throw new IllegalStateException("Supplier code already exists: " + req.code());
        }
        Supplier s = Supplier.builder()
                .code(req.code()).company(req.company()).category(req.category())
                .country(req.country()).rating(req.rating()).contactEmail(req.contactEmail())
                .phone(req.phone()).status(req.status() != null ? req.status() : "ACTIVE")
                .build();
        return toResponse(repository.save(s));
    }

    @Transactional
    public SupplyChainDtos.SupplierResponse update(Long id, SupplyChainDtos.SupplierRequest req) {
        Supplier s = getOrThrow(id);
        String previousStatus = s.getStatus();
        s.setCompany(req.company());
        s.setCategory(req.category());
        s.setCountry(req.country());
        s.setRating(req.rating());
        s.setContactEmail(req.contactEmail());
        s.setPhone(req.phone());
        if (req.status() != null) s.setStatus(req.status());
        Supplier saved = repository.save(s);
        String before = previousStatus == null ? null : previousStatus.toUpperCase();
        String after = saved.getStatus() == null ? null : saved.getStatus().toUpperCase();
        if (before != null && !before.equals(after)) {
            eventPublisher.publishEvent(NotificationEvent.forRoles(
                    java.util.Set.of(ERole.MANAGER, ERole.PURCHASE_OFFICER,
                            ERole.FACTORY_ADMIN, ERole.SUPER_ADMIN),
                    NotificationType.SUPPLIER, "Supplier status changed",
                    saved.getCode() + " is now " + saved.getStatus() + ".",
                    NotificationReferenceType.SUPPLIER, saved.getId(),
                    "SUPPLIER_STATUS:" + saved.getId() + ":" + saved.getStatus()));
        }
        return toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) throw new EntityNotFoundException("Supplier not found: " + id);
        repository.deleteById(id);
    }

    private Supplier getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Supplier not found: " + id));
    }

    private SupplyChainDtos.SupplierResponse toResponse(Supplier s) {
        return new SupplyChainDtos.SupplierResponse(s.getId(), s.getCode(), s.getCompany(), s.getCategory(), s.getCountry(),
                s.getRating(), s.getContactEmail(), s.getPhone(), s.getStatus(),
                s.getCreatedAt(), s.getUpdatedAt());
    }
}
