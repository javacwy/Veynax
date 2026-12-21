package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.ApiResponse;
import com.abc.SpringBootSecqurityEx.dtos.SupplyChainDtos;
import com.abc.SpringBootSecqurityEx.service.ProcurementReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/supply-chain/reports")
@Tag(name = "Procurement Reports", description = "Aggregated procurement analytics")
public class ProcurementReportController {
    private final ProcurementReportService service;

    public ProcurementReportController(ProcurementReportService service) {
        this.service = service;
    }

    @GetMapping("/procurement")
    @PreAuthorize("hasAnyRole('MANAGER','FACTORY_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<SupplyChainDtos.ProcurementReportResponse>> procurement(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String supplierCode,
            @RequestParam(required = false) String currency,
            @RequestParam(required = false) String poStatus) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.generate(from, to, supplierCode, currency, poStatus),
                "Procurement report generated"));
    }
}
