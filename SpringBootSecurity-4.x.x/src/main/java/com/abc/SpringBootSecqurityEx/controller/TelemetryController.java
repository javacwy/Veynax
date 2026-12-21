package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.ApiResponse;
import com.abc.SpringBootSecqurityEx.dtos.OperationalApiDtos;
import com.abc.SpringBootSecqurityEx.entity.ProductionTelemetryEvent;
import com.abc.SpringBootSecqurityEx.repository.ProductionTelemetryEventRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/production/telemetry")
public class TelemetryController {
    private final ProductionTelemetryEventRepository repository;
    public TelemetryController(ProductionTelemetryEventRepository repository) { this.repository = repository; }

    @PostMapping("/events")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FACTORY_ADMIN','SUPERVISOR','OPERATOR')")
    public ResponseEntity<ApiResponse<OperationalApiDtos.TelemetryEventResponse>> record(
            @Valid @RequestBody OperationalApiDtos.TelemetryEventRequest request) {
        ProductionTelemetryEvent event = ProductionTelemetryEvent.builder()
                .sourceId(request.sourceId()).lineCode(request.lineCode()).workCenter(request.workCenter())
                .eventType(request.eventType()).occurredAt(request.occurredAt()).cycleTimeSec(request.cycleTimeSec())
                .outputCount(request.outputCount()).downtimeReason(request.downtimeReason()).receivedAt(Instant.now()).build();
        return ResponseEntity.ok(ApiResponse.ok(toResponse(repository.save(event)), "Telemetry event recorded"));
    }

    @GetMapping("/events")
    public ResponseEntity<ApiResponse<Page<OperationalApiDtos.TelemetryEventResponse>>> search(
            @RequestParam(required = false) String lineCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        if (!from.isBefore(to)) throw new IllegalArgumentException("from must be before to");
        Pageable pageable = PageRequest.of(page, Math.min(size, 200), Sort.by(Sort.Direction.DESC, "occurredAt"));
        Page<ProductionTelemetryEvent> result = lineCode == null || lineCode.isBlank()
                ? repository.findByOccurredAtBetween(from, to, pageable)
                : repository.findByLineCodeAndOccurredAtBetween(lineCode, from, to, pageable);
        return ResponseEntity.ok(ApiResponse.ok(result.map(this::toResponse), "Telemetry events retrieved"));
    }

    private OperationalApiDtos.TelemetryEventResponse toResponse(ProductionTelemetryEvent e) {
        return new OperationalApiDtos.TelemetryEventResponse(e.getId(), e.getSourceId(), e.getLineCode(), e.getWorkCenter(),
                e.getEventType(), e.getOccurredAt(), e.getCycleTimeSec(), e.getOutputCount(), e.getDowntimeReason(), e.getReceivedAt());
    }
}
