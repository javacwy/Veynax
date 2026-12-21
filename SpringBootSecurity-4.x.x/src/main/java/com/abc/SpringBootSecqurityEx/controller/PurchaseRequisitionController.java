package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.ApiResponse;
import com.abc.SpringBootSecqurityEx.dtos.RequisitionDtos;
import com.abc.SpringBootSecqurityEx.service.RequisitionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/supply-chain/requisitions")
@Tag(name = "Purchase Requisitions",
        description = "Requester, purchasing and approval workflow")
public class PurchaseRequisitionController {
    private final RequisitionService service;

    public PurchaseRequisitionController(RequisitionService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Page<RequisitionDtos.RequisitionSummaryResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.findAll(page, size, sort, search, status, priority, from, to),
                "Purchase requisitions retrieved"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<RequisitionDtos.RequisitionDetailResponse>> get(
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.findById(id), "Purchase requisition retrieved"));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<RequisitionDtos.RequisitionDetailResponse>> create(
            @Valid @RequestBody RequisitionDtos.RequisitionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.create(request), "Purchase requisition created (DRAFT)"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<RequisitionDtos.RequisitionDetailResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody RequisitionDtos.RequisitionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.update(id, request), "Purchase requisition updated"));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<RequisitionDtos.RequisitionDetailResponse>> submit(
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.submit(id), "Purchase requisition submitted"));
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('PURCHASE_OFFICER','MANAGER','FACTORY_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<RequisitionDtos.RequisitionDetailResponse>> review(
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.review(id), "Purchase requisition moved to review"));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('MANAGER','FACTORY_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<RequisitionDtos.RequisitionDetailResponse>> approve(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RequisitionDtos.DecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.approve(id, request), "Purchase requisition approved"));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('MANAGER','FACTORY_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<RequisitionDtos.RequisitionDetailResponse>> reject(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RequisitionDtos.DecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.reject(id, request), "Purchase requisition rejected"));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<RequisitionDtos.RequisitionDetailResponse>> cancel(
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.cancel(id), "Purchase requisition cancelled"));
    }

    @PostMapping("/{id}/convert-to-po")
    @PreAuthorize("hasAnyRole('PURCHASE_OFFICER','MANAGER','FACTORY_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<RequisitionDtos.RequisitionDetailResponse>> convert(
            @PathVariable Long id,
            @Valid @RequestBody RequisitionDtos.ConversionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.convertToPurchaseOrder(id, request),
                "Purchase requisition converted to a draft purchase order"));
    }

    @PostMapping(value = "/{id}/attachments",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<RequisitionDtos.AttachmentResponse>> uploadAttachment(
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.uploadAttachment(id, file), "Attachment uploaded"));
    }

    @GetMapping("/{id}/attachments/{attachmentId}/download")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> downloadAttachment(
            @PathVariable Long id, @PathVariable Long attachmentId) {
        RequisitionService.AttachmentDownload download =
                service.downloadAttachment(id, attachmentId);
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(download.contentType());
        } catch (RuntimeException exception) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(download.fileName())
                                .build().toString())
                .body(download.resource());
    }

    @DeleteMapping("/{id}/attachments/{attachmentId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> deleteAttachment(
            @PathVariable Long id, @PathVariable Long attachmentId) {
        service.deleteAttachment(id, attachmentId);
        return ResponseEntity.ok(ApiResponse.ok(null, "Attachment deleted"));
    }
}
