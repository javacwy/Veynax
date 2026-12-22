package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.FactoryDashboardDtos;
import com.abc.SpringBootSecqurityEx.service.FactoryDashboardService;
import com.abc.SpringBootSecqurityEx.service.ApprovalDecisionService;
import com.abc.SpringBootSecqurityEx.service.DashboardInsightsService;
import com.abc.SpringBootSecqurityEx.repository.AuditEventRepository;
import com.abc.SpringBootSecqurityEx.entity.AuditEvent;
import com.abc.SpringBootSecqurityEx.repository.ApprovalRequestRepository;
import com.abc.SpringBootSecqurityEx.repository.UserRepository;
import com.abc.SpringBootSecqurityEx.entity.ApprovalRequest;
import com.abc.SpringBootSecqurityEx.dtos.OperationalApiDtos;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/dashboard/factory")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','SUPERVISOR','QUALITY_INSPECTOR','VIEWER')")
public class FactoryDashboardController {
    private final FactoryDashboardService service;
    private final ApprovalRequestRepository approvals;
    private final UserRepository users;
    private final ApprovalDecisionService decisions;
    private final boolean allowSelfApproval;
    private final DashboardInsightsService insights;
    private final AuditEventRepository audit;
    private final boolean ollamaEnabled;
    public FactoryDashboardController(FactoryDashboardService service, ApprovalRequestRepository approvals, UserRepository users,
            ApprovalDecisionService decisions, DashboardInsightsService insights, AuditEventRepository audit,
            @Value("${approvals.allow-self-approval:false}") boolean allowSelfApproval,
            @Value("${ai.ollama.enabled:false}") boolean ollamaEnabled) {
        this.service = service; this.approvals = approvals; this.users = users; this.decisions = decisions; this.allowSelfApproval = allowSelfApproval; this.insights=insights;this.audit=audit;this.ollamaEnabled=ollamaEnabled;
    }

    @GetMapping("/kpis") public FactoryDashboardDtos.Snapshot kpis() { return service.kpis(); }
    @GetMapping("/model-performance") public FactoryDashboardDtos.Series modelPerformance() { return service.modelPerformance(); }
    @GetMapping("/line-status") public FactoryDashboardDtos.Series lineStatus() { return service.lineStatus(); }
    @GetMapping("/insights")
    public com.abc.SpringBootSecqurityEx.dtos.DashboardInsightDtos.Insights insights(
            @RequestParam(required=false) java.time.LocalDate from,@RequestParam(required=false) java.time.LocalDate to,
            @RequestParam(required=false) String shiftId,@RequestParam(required=false) String lineId,
            @RequestParam(required=false) String modelId,Authentication auth) {
        var result=insights.list(from,to,lineId,modelId);
        if(ollamaEnabled) result.insights().forEach(i->audit.save(AuditEvent.builder().actor(auth.getName()).action("AI_CALL").entityType("AI_INSIGHT").entityId(i.id()).requestId(i.id()).occurredAt(java.time.Instant.now()).summary("answeredBy="+i.phrasedBy()+" phrasing").httpStatus(200).build()));
        return result;
    }
    @GetMapping("/quality-summary") @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','QUALITY_INSPECTOR')")
    public FactoryDashboardDtos.Series qualitySummary() { return service.qualitySummary(); }
    @GetMapping("/maintenance") @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','SUPERVISOR')")
    public FactoryDashboardDtos.Snapshot maintenance() { return service.maintenance(); }
    @GetMapping("/approvals") @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER')")
    public FactoryDashboardDtos.Snapshot approvals(Authentication auth) {
        long count = allowSelfApproval ? approvals.countByStatusIgnoreCase("PENDING")
                : approvals.countByStatusIgnoreCaseAndRequestedByNotIgnoreCase("PENDING", auth.getName());
        return new FactoryDashboardDtos.Snapshot(java.time.Instant.now(), java.util.Map.of("pending", count));
    }
    @GetMapping("/approvals/pending") @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER')")
    public OperationalApiDtos.DashboardApprovals pending(@RequestParam(defaultValue="5") int limit, Authentication auth) {
        int size = Math.max(1, Math.min(limit, 50));
        var page = allowSelfApproval ? approvals.findByStatusIgnoreCase("PENDING", org.springframework.data.domain.PageRequest.of(0,size, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC,"requestedAt")))
                : approvals.findByStatusIgnoreCaseAndRequestedByNotIgnoreCase("PENDING", auth.getName(), org.springframework.data.domain.PageRequest.of(0,size, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC,"requestedAt")));
        var items = page.getContent().stream().map(a -> approvalDto(a)).toList();
        long count = allowSelfApproval ? approvals.countByStatusIgnoreCase("PENDING") : approvals.countByStatusIgnoreCaseAndRequestedByNotIgnoreCase("PENDING", auth.getName());
        return new OperationalApiDtos.DashboardApprovals(java.time.Instant.now(), items, count);
    }
    @PostMapping("/approvals/{id}/approve") @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER')")
    public OperationalApiDtos.ApprovalResponse approve(@PathVariable Long id, @Valid @RequestBody(required=false) OperationalApiDtos.DashboardApprovalDecision body, Authentication auth) {
        return approvalResponse(decisions.decide(id,"APPROVE",body == null ? null : body.comment(),true,auth));
    }
    @PostMapping("/approvals/{id}/reject") @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER')")
    public OperationalApiDtos.ApprovalResponse reject(@PathVariable Long id, @Valid @RequestBody(required=false) OperationalApiDtos.DashboardApprovalDecision body, Authentication auth) {
        return approvalResponse(decisions.decide(id,"REJECT",body == null ? null : body.comment(),true,auth));
    }
    private OperationalApiDtos.DashboardApproval approvalDto(ApprovalRequest a) {
        String name = users.findByUserName(a.getRequestedBy()).map(u -> ((u.getUserFirstName()==null?"":u.getUserFirstName()) + " " + (u.getUserLastName()==null?"":u.getUserLastName())).trim()).filter(s -> !s.isBlank()).orElse(a.getRequestedBy());
        return new OperationalApiDtos.DashboardApproval(a.getId(),a.getType(),a.getEntityId(),a.getTitle(),name,a.getRequestedAt(),Math.max(0,java.time.Duration.between(a.getRequestedAt(),java.time.Instant.now()).toHours()),true);
    }
    private OperationalApiDtos.ApprovalResponse approvalResponse(ApprovalRequest a) {
        return new OperationalApiDtos.ApprovalResponse(a.getId(),a.getType(),a.getEntityType(),a.getEntityId(),a.getTitle(),a.getDetail(),a.getPriority(),a.getRequestedBy(),a.getRequestedAt(),a.getStatus(),a.getDecidedBy(),a.getDecidedAt(),a.getDecisionNote());
    }
    @GetMapping("/activity") public List<FactoryDashboardDtos.Activity> activity() { return service.activity(); }
}
