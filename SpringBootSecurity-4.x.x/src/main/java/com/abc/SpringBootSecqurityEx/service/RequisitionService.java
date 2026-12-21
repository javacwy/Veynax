package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.RequisitionDtos;
import com.abc.SpringBootSecqurityEx.dtos.SupplyChainDtos;
import com.abc.SpringBootSecqurityEx.entity.*;
import com.abc.SpringBootSecqurityEx.enums.ApprovalAction;
import com.abc.SpringBootSecqurityEx.enums.ERole;
import com.abc.SpringBootSecqurityEx.enums.RequisitionPriority;
import com.abc.SpringBootSecqurityEx.enums.RequisitionStatus;
import com.abc.SpringBootSecqurityEx.enums.NotificationReferenceType;
import com.abc.SpringBootSecqurityEx.enums.NotificationType;
import com.abc.SpringBootSecqurityEx.events.NotificationEvent;
import com.abc.SpringBootSecqurityEx.repository.*;
import com.abc.SpringBootSecqurityEx.util.NotFoundException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class RequisitionService {
    private static final Set<RequisitionStatus> CANCELLABLE = Set.of(
            RequisitionStatus.DRAFT, RequisitionStatus.SUBMITTED,
            RequisitionStatus.UNDER_REVIEW);
    private static final Set<RequisitionStatus> ATTACHMENT_EDITABLE = Set.of(
            RequisitionStatus.DRAFT, RequisitionStatus.SUBMITTED,
            RequisitionStatus.UNDER_REVIEW);

    private final PurchaseRequisitionRepository requisitionRepository;
    private final DepartmentRepository departmentRepository;
    private final PartRepository partRepository;
    private final UserRepository userRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderService purchaseOrderService;
    private final RequisitionNumberService numberService;
    private final RequisitionAttachmentStorage attachmentStorage;
    private final ApplicationEventPublisher eventPublisher;

    public RequisitionService(PurchaseRequisitionRepository requisitionRepository,
                              DepartmentRepository departmentRepository,
                              PartRepository partRepository,
                              UserRepository userRepository,
                              PurchaseOrderRepository purchaseOrderRepository,
                              PurchaseOrderService purchaseOrderService,
                              RequisitionNumberService numberService,
                              RequisitionAttachmentStorage attachmentStorage,
                              ApplicationEventPublisher eventPublisher) {
        this.requisitionRepository = requisitionRepository;
        this.departmentRepository = departmentRepository;
        this.partRepository = partRepository;
        this.userRepository = userRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.purchaseOrderService = purchaseOrderService;
        this.numberService = numberService;
        this.attachmentStorage = attachmentStorage;
        this.eventPublisher = eventPublisher;
    }

    // ------------------------------------------------------------------
    // Queries
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<RequisitionDtos.RequisitionSummaryResponse> findAll(
            int page, int size, String sort, String search, String status,
            String priority, LocalDate from, LocalDate to) {
        User user = currentUser();
        Pageable pageable = PageRequest.of(
                Math.max(page, 0), Math.min(Math.max(size, 1), 100), sortFor(sort));
        Specification<PurchaseRequisition> specification =
                specificationFor(user, search, status, priority, from, to);
        return requisitionRepository.findAll(specification, pageable)
                .map(this::toSummary);
    }

    @Transactional(readOnly = true)
    public RequisitionDtos.RequisitionDetailResponse findById(Long id) {
        PurchaseRequisition requisition = getOrThrow(id);
        assertCanView(requisition, currentUser());
        return toDetail(requisition);
    }

    // ------------------------------------------------------------------
    // Requester workflow
    // ------------------------------------------------------------------

    @Transactional
    public RequisitionDtos.RequisitionDetailResponse create(
            RequisitionDtos.RequisitionRequest request) {
        User requester = currentUser();
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new NotFoundException(
                        "Department not found: " + request.departmentId()));
        PurchaseRequisition requisition = PurchaseRequisition.builder()
                .requisitionNumber(numberService.nextNumber())
                .title(request.title().trim())
                .description(trimToNull(request.description()))
                .requester(requester)
                .department(department)
                .priority(parsePriority(request.priority()))
                .status(RequisitionStatus.DRAFT)
                .requiredDeliveryDate(request.requiredDeliveryDate())
                .remarks(trimToNull(request.remarks()))
                .currency(normalizeCurrency(request.currency()))
                .build();
        applyItems(requisition, request.items());
        return toDetail(requisitionRepository.save(requisition));
    }

    @Transactional
    public RequisitionDtos.RequisitionDetailResponse update(
            Long id, RequisitionDtos.RequisitionRequest request) {
        PurchaseRequisition requisition = getForUpdate(id);
        User user = currentUser();
        assertRequester(requisition, user);
        requireStatus(requisition, RequisitionStatus.DRAFT, "Edit");
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new NotFoundException(
                        "Department not found: " + request.departmentId()));
        requisition.setTitle(request.title().trim());
        requisition.setDescription(trimToNull(request.description()));
        requisition.setDepartment(department);
        requisition.setPriority(parsePriority(request.priority()));
        requisition.setRequiredDeliveryDate(request.requiredDeliveryDate());
        requisition.setRemarks(trimToNull(request.remarks()));
        requisition.setCurrency(normalizeCurrency(request.currency()));
        applyItems(requisition, request.items());
        return toDetail(requisitionRepository.save(requisition));
    }

    @Transactional
    public RequisitionDtos.RequisitionDetailResponse submit(Long id) {
        PurchaseRequisition requisition = getForUpdate(id);
        assertRequesterOrAdmin(requisition, currentUser());
        requireStatus(requisition, RequisitionStatus.DRAFT, "Submit");
        if (requisition.getItems().isEmpty()) {
            throw new IllegalStateException(
                    "Cannot submit a requisition without items");
        }
        requisition.setStatus(RequisitionStatus.SUBMITTED);
        requisition.setSubmittedAt(Instant.now());
        eventPublisher.publishEvent(NotificationEvent.forRoles(
                Set.of(ERole.MANAGER, ERole.PURCHASE_OFFICER,
                        ERole.FACTORY_ADMIN, ERole.SUPER_ADMIN),
                NotificationType.APPROVAL, "Requisition submitted",
                requisition.getRequisitionNumber() + " \"" + requisition.getTitle()
                        + "\" was submitted by " + currentUser().getUserName() + ".",
                NotificationReferenceType.REQUISITION, requisition.getId(),
                "PR_SUBMITTED:" + requisition.getId()));
        return toDetail(requisitionRepository.save(requisition));
    }

    @Transactional
    public RequisitionDtos.RequisitionDetailResponse cancel(Long id) {
        PurchaseRequisition requisition = getForUpdate(id);
        User user = currentUser();
        if (!isRequester(requisition, user) && !isAdmin(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the requester or an administrator can cancel this requisition");
        }
        if (!CANCELLABLE.contains(requisition.getStatus())) {
            throw new IllegalStateException(
                    "Cannot cancel a requisition in status " + requisition.getStatus());
        }
        requisition.setStatus(RequisitionStatus.CANCELLED);
        eventPublisher.publishEvent(NotificationEvent.forRoles(
                Set.of(ERole.MANAGER, ERole.PURCHASE_OFFICER,
                        ERole.FACTORY_ADMIN, ERole.SUPER_ADMIN),
                NotificationType.REQUISITION, "Requisition cancelled",
                requisition.getRequisitionNumber() + " was cancelled by "
                        + user.getUserName() + ".",
                NotificationReferenceType.REQUISITION, requisition.getId(),
                "PR_CANCELLED:" + requisition.getId()));
        return toDetail(requisitionRepository.save(requisition));
    }

    // ------------------------------------------------------------------
    // Review and approval
    // ------------------------------------------------------------------

    @Transactional
    public RequisitionDtos.RequisitionDetailResponse review(Long id) {
        PurchaseRequisition requisition = getForUpdate(id);
        requireStatus(requisition, RequisitionStatus.SUBMITTED, "Review");
        requisition.setStatus(RequisitionStatus.UNDER_REVIEW);
        eventPublisher.publishEvent(NotificationEvent.forUser(
                requisition.getRequester().getUserName(),
                NotificationType.APPROVAL, "Requisition under review",
                requisition.getRequisitionNumber() + " is now under review.",
                NotificationReferenceType.REQUISITION, requisition.getId(),
                "PR_REVIEW:" + requisition.getId()));
        return toDetail(requisitionRepository.save(requisition));
    }

    @Transactional
    public RequisitionDtos.RequisitionDetailResponse approve(
            Long id, RequisitionDtos.DecisionRequest request) {
        PurchaseRequisition requisition = getForUpdate(id);
        User approver = currentUser();
        requireDecidable(requisition, "Approve");
        if (isRequester(requisition, approver)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You cannot approve your own requisition");
        }
        requisition.setStatus(RequisitionStatus.APPROVED);
        requisition.addApproval(approval(approver, ApprovalAction.APPROVED,
                request == null ? null : request.comments()));
        eventPublisher.publishEvent(NotificationEvent.forUser(
                requisition.getRequester().getUserName(),
                NotificationType.APPROVAL, "Requisition approved",
                requisition.getRequisitionNumber() + " was approved by "
                        + approver.getUserName() + ".",
                NotificationReferenceType.REQUISITION, requisition.getId(),
                "PR_APPROVED:" + requisition.getId()));
        return toDetail(requisitionRepository.save(requisition));
    }

    @Transactional
    public RequisitionDtos.RequisitionDetailResponse reject(
            Long id, RequisitionDtos.DecisionRequest request) {
        PurchaseRequisition requisition = getForUpdate(id);
        User approver = currentUser();
        requireDecidable(requisition, "Reject");
        if (isRequester(requisition, approver)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You cannot reject your own requisition");
        }
        String comments = request == null ? null : trimToNull(request.comments());
        if (comments == null) {
            throw new IllegalArgumentException("A rejection reason is required");
        }
        requisition.setStatus(RequisitionStatus.REJECTED);
        requisition.addApproval(
                approval(approver, ApprovalAction.REJECTED, comments));
        eventPublisher.publishEvent(NotificationEvent.forUser(
                requisition.getRequester().getUserName(),
                NotificationType.APPROVAL, "Requisition rejected",
                requisition.getRequisitionNumber() + " was rejected: " + comments,
                NotificationReferenceType.REQUISITION, requisition.getId(),
                "PR_REJECTED:" + requisition.getId()));
        return toDetail(requisitionRepository.save(requisition));
    }

    // ------------------------------------------------------------------
    // Purchase order conversion
    // ------------------------------------------------------------------

    @Transactional
    public RequisitionDtos.RequisitionDetailResponse convertToPurchaseOrder(
            Long id, RequisitionDtos.ConversionRequest request) {
        PurchaseRequisition requisition = getForUpdate(id);
        requireStatus(requisition, RequisitionStatus.APPROVED, "Convert");
        if (purchaseOrderRepository.existsByPurchaseRequisitionId(requisition.getId())) {
            throw new IllegalStateException(
                    "Requisition was already converted to a purchase order");
        }

        List<SupplyChainDtos.PoItemRequest> items = requisition.getItems().stream()
                .map(this::toPoItem)
                .toList();
        String notes = "Converted from " + requisition.getRequisitionNumber();
        if (request.notes() != null && !request.notes().isBlank()) {
            notes += " - " + request.notes().trim();
        }
        SupplyChainDtos.PurchaseOrderRequest poRequest =
                new SupplyChainDtos.PurchaseOrderRequest(
                        request.poNumber().trim(), request.supplierCode().trim(),
                        LocalDate.now(), requisition.getCurrency(),
                        requisition.getRequester().getUserName(), notes, items);
        SupplyChainDtos.PurchaseOrderResponse created =
                purchaseOrderService.create(poRequest);

        PurchaseOrder purchaseOrder = purchaseOrderRepository.findById(created.id())
                .orElseThrow(() -> new NotFoundException(
                        "Converted purchase order not found: " + created.id()));
        purchaseOrder.setPurchaseRequisition(requisition);
        purchaseOrderRepository.save(purchaseOrder);

        requisition.setStatus(RequisitionStatus.CONVERTED_TO_PO);
        return toDetail(requisitionRepository.save(requisition));
    }

    private SupplyChainDtos.PoItemRequest toPoItem(PurchaseRequisitionItem item) {
        Part part = item.getPart();
        BigDecimal normalized = item.getQuantity().stripTrailingZeros();
        int quantity;
        try {
            quantity = normalized.intValueExact();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "Purchase order items require whole quantities. Part "
                            + part.getPartCode() + " has " + item.getQuantity());
        }
        BigDecimal unitPrice = item.getEstimatedUnitPrice() != null
                ? item.getEstimatedUnitPrice()
                : part.getStandardCost();
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "A positive unit price is required for part " + part.getPartCode());
        }
        return new SupplyChainDtos.PoItemRequest(
                part.getPartCode(), part.getName(), quantity, unitPrice);
    }

    // ------------------------------------------------------------------
    // Attachments
    // ------------------------------------------------------------------

    @Transactional
    public RequisitionDtos.AttachmentResponse uploadAttachment(
            Long requisitionId, MultipartFile file) {
        PurchaseRequisition requisition = getOrThrow(requisitionId);
        User user = currentUser();
        assertRequesterOrAdmin(requisition, user);
        if (!ATTACHMENT_EDITABLE.contains(requisition.getStatus())) {
            throw new IllegalStateException(
                    "Attachments cannot be changed in status " + requisition.getStatus());
        }
        RequisitionAttachmentStorage.StoredAttachment stored =
                attachmentStorage.store(file);
        try {
            RequisitionAttachment attachment = RequisitionAttachment.builder()
                    .requisition(requisition)
                    .fileName(stored.originalName())
                    .storedName(stored.storedName())
                    .contentType(stored.contentType())
                    .fileSize(stored.size())
                    .uploadedBy(user.getUserName())
                    .uploadedAt(Instant.now())
                    .build();
            requisition.getAttachments().add(attachment);
            requisitionRepository.save(requisition);
            return toAttachment(attachment);
        } catch (RuntimeException exception) {
            attachmentStorage.delete(stored.storedName());
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public AttachmentDownload downloadAttachment(
            Long requisitionId, Long attachmentId) {
        PurchaseRequisition requisition = getOrThrow(requisitionId);
        assertCanView(requisition, currentUser());
        RequisitionAttachment attachment = findAttachment(requisition, attachmentId);
        Resource resource = attachmentStorage.load(attachment.getStoredName());
        return new AttachmentDownload(
                attachment.getFileName(), attachment.getContentType(), resource);
    }

    @Transactional
    public void deleteAttachment(Long requisitionId, Long attachmentId) {
        PurchaseRequisition requisition = getOrThrow(requisitionId);
        User user = currentUser();
        assertRequesterOrAdmin(requisition, user);
        if (requisition.getStatus() == RequisitionStatus.CONVERTED_TO_PO) {
            throw new IllegalStateException(
                    "Attachments of a converted requisition cannot be deleted");
        }
        RequisitionAttachment attachment = findAttachment(requisition, attachmentId);
        requisition.getAttachments().remove(attachment);
        requisitionRepository.save(requisition);
        attachmentStorage.delete(attachment.getStoredName());
    }

    private RequisitionAttachment findAttachment(
            PurchaseRequisition requisition, Long attachmentId) {
        return requisition.getAttachments().stream()
                .filter(attachment -> attachment.getId().equals(attachmentId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException(
                        "Attachment not found: " + attachmentId));
    }

    // ------------------------------------------------------------------
    // Mapping
    // ------------------------------------------------------------------

    private RequisitionDtos.RequisitionSummaryResponse toSummary(
            PurchaseRequisition requisition) {
        return new RequisitionDtos.RequisitionSummaryResponse(
                requisition.getId(), requisition.getRequisitionNumber(),
                requisition.getTitle(), requisition.getRequester().getUserName(),
                fullName(requisition.getRequester()),
                requisition.getDepartment().getId(),
                requisition.getDepartment().getName(),
                requisition.getPriority().name(), requisition.getStatus().name(),
                requisition.getRequiredDeliveryDate(),
                requisition.getItems().size(), requisition.estimatedTotalAmount(),
                requisition.getSubmittedAt(), requisition.getCreatedAt(),
                requisition.getUpdatedAt());
    }

    private RequisitionDtos.RequisitionDetailResponse toDetail(
            PurchaseRequisition requisition) {
        Optional<PurchaseOrder> converted = requisition.getId() == null
                ? Optional.empty()
                : purchaseOrderRepository.findByPurchaseRequisitionId(requisition.getId());
        List<RequisitionDtos.RequisitionItemResponse> items = requisition.getItems()
                .stream().map(this::toItem).toList();
        List<RequisitionDtos.ApprovalResponse> approvals = requisition.getApprovals()
                .stream()
                .sorted((a, b) -> a.getActionDate().compareTo(b.getActionDate()))
                .map(a -> new RequisitionDtos.ApprovalResponse(
                        a.getId(), a.getApprover().getUserName(),
                        a.getAction().name(), a.getComments(), a.getActionDate()))
                .toList();
        List<RequisitionDtos.AttachmentResponse> attachments =
                requisition.getAttachments().stream()
                        .sorted((a, b) -> a.getUploadedAt().compareTo(b.getUploadedAt()))
                        .map(this::toAttachment)
                        .toList();
        return new RequisitionDtos.RequisitionDetailResponse(
                requisition.getId(), requisition.getRequisitionNumber(),
                requisition.getTitle(), requisition.getDescription(),
                requisition.getRequester().getUserName(),
                fullName(requisition.getRequester()),
                requisition.getDepartment().getId(),
                requisition.getDepartment().getName(),
                requisition.getPriority().name(), requisition.getStatus().name(),
                requisition.getRequiredDeliveryDate(), requisition.getRemarks(),
                requisition.getSubmittedAt(), requisition.getCreatedAt(),
                requisition.getUpdatedAt(), requisition.estimatedTotalAmount(),
                requisition.getCurrency(),
                items, approvals, attachments,
                converted.map(PurchaseOrder::getId).orElse(null),
                converted.map(PurchaseOrder::getPoNumber).orElse(null));
    }

    private RequisitionDtos.RequisitionItemResponse toItem(
            PurchaseRequisitionItem item) {
        return new RequisitionDtos.RequisitionItemResponse(
                item.getId(), item.getPart().getId(),
                item.getPart().getPartCode(), item.getPart().getName(),
                item.getUnitOfMeasurement(), item.getQuantity(),
                item.getEstimatedUnitPrice(), item.estimatedLineTotal(),
                item.getRemarks());
    }

    private RequisitionDtos.AttachmentResponse toAttachment(
            RequisitionAttachment attachment) {
        return new RequisitionDtos.AttachmentResponse(
                attachment.getId(), attachment.getFileName(),
                attachment.getContentType(), attachment.getFileSize(),
                attachment.getUploadedBy(), attachment.getUploadedAt());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private PurchaseRequisition getOrThrow(Long id) {
        return requisitionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Purchase requisition not found: " + id));
    }

    private PurchaseRequisition getForUpdate(Long id) {
        return requisitionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(
                        "Purchase requisition not found: " + id));
    }

    private User currentUser() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Authentication required");
        }
        return userRepository.findByUserName(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Unknown user"));
    }

    private static boolean hasAnyRole(User user, ERole... roles) {
        if (user.getRoles() == null) {
            return false;
        }
        for (ERole role : roles) {
            if (user.getRoles().contains(role)) {
                return true;
            }
        }
        return false;
    }

    private static boolean canSeeAllRequisitions(User user) {
        return hasAnyRole(user, ERole.PURCHASE_OFFICER, ERole.MANAGER,
                ERole.FACTORY_ADMIN, ERole.SUPER_ADMIN);
    }

    private static boolean isAdmin(User user) {
        return hasAnyRole(user, ERole.FACTORY_ADMIN, ERole.SUPER_ADMIN);
    }

    private static boolean isRequester(PurchaseRequisition requisition, User user) {
        return requisition.getRequester().getUserName().equals(user.getUserName());
    }

    private static void assertCanView(PurchaseRequisition requisition, User user) {
        if (!isRequester(requisition, user) && !canSeeAllRequisitions(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You are not allowed to view this requisition");
        }
    }

    private static void assertRequester(PurchaseRequisition requisition, User user) {
        if (!isRequester(requisition, user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the requester can modify this requisition");
        }
    }

    private static void assertRequesterOrAdmin(
            PurchaseRequisition requisition, User user) {
        if (!isRequester(requisition, user) && !isAdmin(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the requester or an administrator can modify this requisition");
        }
    }

    private static void requireStatus(PurchaseRequisition requisition,
                                      RequisitionStatus expected, String action) {
        if (requisition.getStatus() != expected) {
            throw new IllegalStateException(action + " requires status " + expected
                    + " but the current status is " + requisition.getStatus());
        }
    }

    /** Managers may decide a submitted request directly or after review. */
    private static void requireDecidable(PurchaseRequisition requisition,
                                         String action) {
        RequisitionStatus status = requisition.getStatus();
        if (status != RequisitionStatus.SUBMITTED
                && status != RequisitionStatus.UNDER_REVIEW) {
            throw new IllegalStateException(action + " requires status SUBMITTED or "
                    + "UNDER_REVIEW but the current status is " + status);
        }
    }

    private RequisitionApproval approval(User approver, ApprovalAction action,
                                         String comments) {
        return RequisitionApproval.builder()
                .approver(approver)
                .action(action)
                .comments(trimToNull(comments))
                .actionDate(Instant.now())
                .build();
    }

    private void applyItems(PurchaseRequisition requisition,
                            List<RequisitionDtos.RequisitionItemRequest> items) {
        Set<Long> seenPartIds = new HashSet<>();
        requisition.getItems().clear();
        for (RequisitionDtos.RequisitionItemRequest item : items) {
            Part part = partRepository.findByPartCodeIgnoreCase(item.partCode().trim())
                    .orElseThrow(() -> new NotFoundException(
                            "Part not found: " + item.partCode()));
            if (!seenPartIds.add(part.getId())) {
                throw new IllegalArgumentException(
                        "Duplicate part in requisition: " + part.getPartCode());
            }
            if (!"ACTIVE".equalsIgnoreCase(part.getStatus())) {
                throw new IllegalArgumentException(
                        "Part is not active: " + part.getPartCode());
            }
            requisition.addItem(PurchaseRequisitionItem.builder()
                    .part(part)
                    .quantity(item.quantity())
                    .unitOfMeasurement(part.getUom())
                    .estimatedUnitPrice(item.estimatedUnitPrice())
                    .remarks(trimToNull(item.remarks()))
                    .build());
        }
    }

    private Specification<PurchaseRequisition> specificationFor(
            User user, String search, String status, String priority,
            LocalDate from, LocalDate to) {
        final String requester = canSeeAllRequisitions(user)
                ? null : user.getUserName();
        final RequisitionStatus statusFilter = parseStatus(status);
        final RequisitionPriority priorityFilter = parsePriorityFilter(priority);
        final String term = trimToNull(search);
        final Instant fromInstant = from == null ? null
                : from.atStartOfDay(ZoneOffset.UTC).toInstant();
        final Instant toInstant = to == null ? null
                : to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (requester != null) {
                predicates.add(builder.equal(
                        root.get("requester").get("userName"), requester));
            }
            if (statusFilter != null) {
                predicates.add(builder.equal(root.get("status"), statusFilter));
            }
            if (priorityFilter != null) {
                predicates.add(builder.equal(root.get("priority"), priorityFilter));
            }
            if (term != null) {
                String like = "%" + term.toLowerCase() + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("requisitionNumber")), like),
                        builder.like(builder.lower(root.get("title")), like),
                        builder.like(builder.lower(
                                builder.coalesce(root.<String>get("description"), "")), like)));
            }
            if (fromInstant != null) {
                predicates.add(builder.greaterThanOrEqualTo(
                        root.get("createdAt"), fromInstant));
            }
            if (toInstant != null) {
                predicates.add(builder.lessThan(root.get("createdAt"), toInstant));
            }
            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static Sort sortFor(String sort) {
        String value = sort == null || sort.isBlank() ? "newest" : sort.trim();
        return switch (value) {
            case "newest" -> Sort.by(Sort.Direction.DESC, "createdAt");
            case "oldest" -> Sort.by(Sort.Direction.ASC, "createdAt");
            case "status" -> Sort.by(Sort.Direction.ASC, "status")
                    .and(Sort.by(Sort.Direction.DESC, "createdAt"));
            case "priority" -> Sort.by(Sort.Direction.DESC, "priority")
                    .and(Sort.by(Sort.Direction.DESC, "createdAt"));
            default -> throw new IllegalArgumentException(
                    "Invalid sort: " + sort + ". Allowed: newest, oldest, status, priority");
        };
    }

    private static RequisitionPriority parsePriority(String value) {
        if (value == null || value.isBlank()) {
            return RequisitionPriority.NORMAL;
        }
        try {
            return RequisitionPriority.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid priority: " + value + ". Allowed: LOW, NORMAL, HIGH, URGENT");
        }
    }

    private static RequisitionPriority parsePriorityFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return parsePriority(value);
    }

    private static RequisitionStatus parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return RequisitionStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid status: " + value + ". Allowed: " + List.of(RequisitionStatus.values()));
        }
    }

    private static String fullName(User user) {
        String first = user.getUserFirstName() == null ? "" : user.getUserFirstName().trim();
        String last = user.getUserLastName() == null ? "" : user.getUserLastName().trim();
        String joined = (first + " " + last).trim();
        return joined.isEmpty() ? user.getUserName() : joined;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String normalizeCurrency(String value) {
        if (value == null || value.isBlank()) {
            return "USD";
        }
        return value.trim().toUpperCase();
    }

    public record AttachmentDownload(
            String fileName, String contentType, Resource resource) {}
}
