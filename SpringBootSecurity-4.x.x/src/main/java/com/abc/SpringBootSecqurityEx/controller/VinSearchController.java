package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.ApiResponse;
import com.abc.SpringBootSecqurityEx.dtos.OperationalApiDtos;
import com.abc.SpringBootSecqurityEx.entity.SalesOrder;
import com.abc.SpringBootSecqurityEx.repository.SalesOrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/vehicles/vins")
public class VinSearchController {
    private final SalesOrderRepository repository;
    public VinSearchController(SalesOrderRepository repository) { this.repository = repository; }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<OperationalApiDtos.VinSearchResponse>>> search(
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 200), Sort.by(Sort.Direction.DESC, "id"));
        Page<SalesOrder> orders = query == null || query.isBlank()
                ? repository.findByVinIsNotNull(pageable)
                : repository.findByVinContainingIgnoreCase(query.trim(), pageable);
        return ResponseEntity.ok(ApiResponse.ok(orders.map(order -> new OperationalApiDtos.VinSearchResponse(
                order.getVin(), order.getModelCode(), order.getSoNumber(), order.getStatus(), order.getPaymentStatus())),
                "Allocated sales VINs retrieved"));
    }
}
