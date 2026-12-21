package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.ApiResponse;
import com.abc.SpringBootSecqurityEx.dtos.OperationalApiDtos;
import com.abc.SpringBootSecqurityEx.repository.AuditEventRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1/audit/events")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER')")
public class AuditController {
    private final AuditEventRepository repository;
    public AuditController(AuditEventRepository repository) { this.repository = repository; }

    @GetMapping
    public ResponseEntity<ApiResponse<org.springframework.data.domain.Page<OperationalApiDtos.AuditEventResponse>>> search(
            @RequestParam(required = false) String actor, @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("from must not be after to");
        var events = repository.search(blankToNull(actor), blankToNull(entityType), blankToNull(action), from, to,
                PageRequest.of(page, Math.min(size, 200), Sort.by(Sort.Direction.DESC, "occurredAt")))
                .map(e -> new OperationalApiDtos.AuditEventResponse(e.getId(), e.getActor(), e.getRole(), e.getAction(),
                        e.getEntityType(), e.getEntityId(), e.getOccurredAt(), e.getRequestId(), e.getIpAddress(), e.getSummary(), e.getHttpStatus()));
        return ResponseEntity.ok(ApiResponse.ok(events, "Audit events retrieved"));
    }
    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value; }
}
