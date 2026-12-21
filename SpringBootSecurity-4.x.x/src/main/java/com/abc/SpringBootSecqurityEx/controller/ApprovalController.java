package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.ApiResponse;
import com.abc.SpringBootSecqurityEx.dtos.OperationalApiDtos;
import com.abc.SpringBootSecqurityEx.entity.ApprovalRequest;
import com.abc.SpringBootSecqurityEx.repository.ApprovalRequestRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/approvals")
public class ApprovalController {
    private final ApprovalRequestRepository repository;
    public ApprovalController(ApprovalRequestRepository repository) { this.repository = repository; }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','SUPERVISOR')")
    public ResponseEntity<ApiResponse<Page<OperationalApiDtos.ApprovalResponse>>> list(
            @RequestParam(defaultValue = "PENDING") String status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        Page<ApprovalRequest> records = repository.findByStatusIgnoreCase(status,
                PageRequest.of(page, Math.min(size, 200), Sort.by(Sort.Direction.DESC, "requestedAt")));
        return ResponseEntity.ok(ApiResponse.ok(records.map(this::toResponse), "Approval requests retrieved"));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','SUPERVISOR')")
    public ResponseEntity<ApiResponse<OperationalApiDtos.ApprovalResponse>> create(
            @Valid @RequestBody OperationalApiDtos.ApprovalRequestCreate request, Authentication authentication) {
        ApprovalRequest record = ApprovalRequest.builder().type(request.type()).entityType(request.entityType())
                .entityId(request.entityId()).title(request.title()).detail(request.detail()).priority(request.priority())
                .requestedBy(authentication.getName()).requestedAt(Instant.now()).status("PENDING").build();
        return ResponseEntity.ok(ApiResponse.ok(toResponse(repository.save(record)), "Approval request created"));
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER')")
    @Transactional
    public ResponseEntity<ApiResponse<OperationalApiDtos.ApprovalResponse>> decide(
            @PathVariable Long id, @Valid @RequestBody OperationalApiDtos.ApprovalDecisionRequest request,
            Authentication authentication) {
        ApprovalRequest record = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Approval request not found"));
        if (!"PENDING".equals(record.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending requests can receive a decision");
        record.setStatus("APPROVE".equals(request.decision()) ? "APPROVED" : "REJECTED");
        record.setDecidedBy(authentication.getName());
        record.setDecidedAt(Instant.now());
        record.setDecisionNote(request.decisionNote());
        return ResponseEntity.ok(ApiResponse.ok(toResponse(repository.save(record)), "Approval decision recorded"));
    }

    private OperationalApiDtos.ApprovalResponse toResponse(ApprovalRequest e) {
        return new OperationalApiDtos.ApprovalResponse(e.getId(), e.getType(), e.getEntityType(), e.getEntityId(), e.getTitle(),
                e.getDetail(), e.getPriority(), e.getRequestedBy(), e.getRequestedAt(), e.getStatus(), e.getDecidedBy(),
                e.getDecidedAt(), e.getDecisionNote());
    }
}
