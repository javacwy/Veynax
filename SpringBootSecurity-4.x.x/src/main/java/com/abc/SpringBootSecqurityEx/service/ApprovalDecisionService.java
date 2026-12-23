package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.entity.ApprovalRequest;
import com.abc.SpringBootSecqurityEx.entity.AuditEvent;
import com.abc.SpringBootSecqurityEx.repository.ApprovalRequestRepository;
import com.abc.SpringBootSecqurityEx.repository.AuditEventRepository;
import com.abc.SpringBootSecqurityEx.repository.PartRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
public class ApprovalDecisionService {
    private final ApprovalRequestRepository requests;
    private final AuditEventRepository audit;
    private final PartRepository parts;
    private final boolean allowSelfApproval;

    public ApprovalDecisionService(ApprovalRequestRepository requests, AuditEventRepository audit, PartRepository parts,
            @Value("${approvals.allow-self-approval:false}") boolean allowSelfApproval) {
        this.requests = requests; this.audit = audit; this.parts = parts; this.allowSelfApproval = allowSelfApproval;
    }

    @Transactional
    public ApprovalRequest decide(Long id, String decision, String comment, boolean requireCommentOnReject,
                                  Authentication authentication) {
        ApprovalRequest record = requests.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Approval request not found"));
        String actor = authentication.getName();
        if ("PART_ACTIVATION".equalsIgnoreCase(record.getType()) && record.getRequiredRole() != null) {
            String requiredAuthority = "ROLE_" + record.getRequiredRole().toUpperCase(java.util.Locale.ROOT);
            if (authentication.getAuthorities().stream().noneMatch(a -> requiredAuthority.equals(a.getAuthority())))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have the required role to approve this part type");
        }
        if (!allowSelfApproval && record.getRequestedBy().equalsIgnoreCase(actor))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot decide your own approval request");
        if (!"PENDING".equalsIgnoreCase(record.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending requests can receive a decision");
        boolean approve = "APPROVE".equalsIgnoreCase(decision);
        if (!approve && requireCommentOnReject && (comment == null || comment.isBlank()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A comment is required when rejecting an approval request");
        Instant now = Instant.now();
        record.setStatus(approve ? "APPROVED" : "REJECTED");
        record.setDecidedBy(actor); record.setDecidedAt(now); record.setDecisionNote(comment);
        requests.save(record);
        if ("PART_ACTIVATION".equalsIgnoreCase(record.getType()) && "PART".equalsIgnoreCase(record.getEntityType())) {
            Long partId;
            try { partId = Long.valueOf(record.getEntityId()); }
            catch (NumberFormatException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT, "Approval refers to an invalid part"); }
            var part = parts.findPartForUpdateById(partId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Part not found"));
            if (!"PENDING_APPROVAL".equalsIgnoreCase(part.getStatus()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Part is no longer awaiting activation approval");
            part.setStatus(approve ? "ACTIVE" : "DRAFT");
        }
        String safeComment = comment == null ? "" : comment;
        String summary = "APPROVAL_DECISION decision=" + record.getStatus() + " type=" + record.getType()
                + " comment=" + safeComment;
        audit.save(AuditEvent.builder().actor(actor).action("APPROVAL").entityType("APPROVAL_REQUEST")
                .entityId(String.valueOf(id)).requestId(String.valueOf(id)).occurredAt(now).summary(summary)
                .httpStatus(200).build());
        return record;
    }
}
