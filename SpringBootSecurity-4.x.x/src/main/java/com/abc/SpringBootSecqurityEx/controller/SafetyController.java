package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.ApiResponse;
import com.abc.SpringBootSecqurityEx.dtos.OperationalApiDtos;
import com.abc.SpringBootSecqurityEx.entity.PpeCheck;
import com.abc.SpringBootSecqurityEx.entity.SafetyIncident;
import com.abc.SpringBootSecqurityEx.repository.PpeCheckRepository;
import com.abc.SpringBootSecqurityEx.repository.SafetyIncidentRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/safety")
public class SafetyController {
    private final SafetyIncidentRepository incidents;
    private final PpeCheckRepository ppeChecks;
    public SafetyController(SafetyIncidentRepository incidents, PpeCheckRepository ppeChecks) {
        this.incidents = incidents; this.ppeChecks = ppeChecks;
    }

    @GetMapping("/incidents")
    public ResponseEntity<ApiResponse<Page<SafetyIncident>>> incidents(
            @RequestParam(required = false) String type, @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, Math.min(size, 200), Sort.by(Sort.Direction.DESC, "occurredAt"));
        Page<SafetyIncident> result;
        if (type != null && status != null) result = incidents.findByTypeIgnoreCaseAndStatusIgnoreCase(type, status, pageable);
        else if (type != null) result = incidents.findByTypeIgnoreCase(type, pageable);
        else if (status != null) result = incidents.findByStatusIgnoreCase(status, pageable);
        else result = incidents.findAll(pageable);
        return ResponseEntity.ok(ApiResponse.ok(result, "Safety incidents retrieved"));
    }

    @PostMapping("/incidents")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','SUPERVISOR','OPERATOR')")
    public ResponseEntity<ApiResponse<SafetyIncident>> reportIncident(
            @Valid @RequestBody OperationalApiDtos.SafetyIncidentRequest request, Authentication authentication) {
        SafetyIncident incident = SafetyIncident.builder().type(request.type()).severity(request.severity())
                .location(request.location()).description(request.description()).occurredAt(request.occurredAt())
                .reportedBy(authentication.getName()).status("OPEN").build();
        return ResponseEntity.ok(ApiResponse.ok(incidents.save(incident), "Safety incident recorded"));
    }

    @GetMapping("/ppe-checks")
    public ResponseEntity<ApiResponse<Page<PpeCheck>>> ppeChecks(
            @RequestParam(required = false) String area,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, Math.min(size, 200), Sort.by(Sort.Direction.DESC, "checkedAt"));
        Page<PpeCheck> result = area == null || area.isBlank() ? ppeChecks.findAll(pageable) : ppeChecks.findByAreaContainingIgnoreCase(area, pageable);
        return ResponseEntity.ok(ApiResponse.ok(result, "PPE checks retrieved"));
    }

    @PostMapping("/ppe-checks")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','MANAGER','SUPERVISOR')")
    public ResponseEntity<ApiResponse<PpeCheck>> recordPpeCheck(
            @Valid @RequestBody OperationalApiDtos.PpeCheckRequest request, Authentication authentication) {
        PpeCheck check = PpeCheck.builder().area(request.area()).requiredPpe(request.requiredPpe())
                .compliancePercent(request.compliancePercent()).checkedAt(request.checkedAt())
                .checkedBy(authentication.getName()).build();
        return ResponseEntity.ok(ApiResponse.ok(ppeChecks.save(check), "PPE check recorded"));
    }
}
