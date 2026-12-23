package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.ApiResponse;
import com.abc.SpringBootSecqurityEx.dtos.PartCatalogDtos;
import com.abc.SpringBootSecqurityEx.service.PartCatalogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

@RestController
@RequestMapping("/api/v1/engineering/parts")
@PreAuthorize("isAuthenticated()")
public class PartCatalogController {
    private final PartCatalogService service;
    public PartCatalogController(PartCatalogService service) { this.service = service; }

    @GetMapping("/catalog")
    public ApiResponse<?> list(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "100") int size,
                               @RequestParam(defaultValue = "partCode") String sort,
                               @RequestParam(required = false) String search,
                               @RequestParam(required = false) String category,
                               @RequestParam(required = false) String status) {
        return ApiResponse.ok(service.list(search, category, status, PageRequest.of(page, Math.min(Math.max(size, 1), 100), Sort.by(sort).ascending())), "Catalog parts retrieved");
    }

    @GetMapping("/catalog/overview")
    public ApiResponse<PartCatalogDtos.Overview> overview() {
        return ApiResponse.ok(service.overview(), "Catalog overview retrieved");
    }

    @GetMapping("/{partId}/catalog/technical-specifications")
    public ApiResponse<PartCatalogDtos.Technical> technical(@PathVariable Long partId) { return ApiResponse.ok(service.technical(partId), "Technical specifications retrieved"); }
    @GetMapping("/{partId}/catalog/vehicle-compatibility")
    public ApiResponse<List<PartCatalogDtos.Compatibility>> compatibility(@PathVariable Long partId) { return ApiResponse.ok(service.compatibility(partId), "Vehicle compatibility retrieved"); }
    @GetMapping("/{partId}/catalog/suppliers")
    public ApiResponse<List<PartCatalogDtos.Supplier>> suppliers(@PathVariable Long partId) { return ApiResponse.ok(service.suppliers(partId), "Part suppliers retrieved"); }
    @GetMapping("/{partId}/catalog/inventory")
    public ApiResponse<List<PartCatalogDtos.Inventory>> inventory(@PathVariable Long partId) { return ApiResponse.ok(service.inventory(partId), "Part inventory retrieved"); }
    @GetMapping("/{partId}/catalog/bom-usage")
    public ApiResponse<PartCatalogDtos.BomUsage> bom(@PathVariable Long partId) { return ApiResponse.ok(service.bom(partId), "Part BOM usage retrieved"); }
    @GetMapping("/{partId}/catalog/history")
    public ApiResponse<List<PartCatalogDtos.Change>> history(@PathVariable Long partId) { return ApiResponse.ok(service.history(partId), "Part history retrieved"); }
}
