package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.ApiResponse;
import com.abc.SpringBootSecqurityEx.dtos.RequisitionDtos;
import com.abc.SpringBootSecqurityEx.service.DepartmentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/supply-chain/departments")
@Tag(name = "Departments", description = "Department master used by requisitions")
public class DepartmentController {
    private final DepartmentService service;

    public DepartmentController(DepartmentService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<RequisitionDtos.DepartmentResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(
                service.findAll(), "Departments retrieved"));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FACTORY_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<RequisitionDtos.DepartmentResponse>> create(
            @Valid @RequestBody RequisitionDtos.DepartmentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.create(request), "Department created"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('FACTORY_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<RequisitionDtos.DepartmentResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody RequisitionDtos.DepartmentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.update(id, request), "Department updated"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('FACTORY_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Department deleted"));
    }
}
