package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.ApiResponse;
import com.abc.SpringBootSecqurityEx.dtos.SupplyChainDtos;
import com.abc.SpringBootSecqurityEx.service.PurchaseOrderDocumentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/supply-chain/purchase-orders/{poId}/documents")
@Tag(name = "Purchase Order Documents",
        description = "Versioned VEYNAX purchase order PDFs")
@PreAuthorize("hasAnyRole('PURCHASE_OFFICER','MANAGER','FACTORY_ADMIN','SUPER_ADMIN')")
public class PurchaseOrderDocumentController {
    private final PurchaseOrderDocumentService service;

    public PurchaseOrderDocumentController(PurchaseOrderDocumentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SupplyChainDtos.PurchaseOrderDocumentResponse>> generate(
            @PathVariable Long poId) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.generate(poId), "Purchase order PDF generated"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SupplyChainDtos.PurchaseOrderDocumentResponse>>> list(
            @PathVariable Long poId) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.findAll(poId), "Purchase order documents retrieved"));
    }

    @GetMapping("/{documentId}")
    public ResponseEntity<ApiResponse<SupplyChainDtos.PurchaseOrderDocumentResponse>> metadata(
            @PathVariable Long poId, @PathVariable Long documentId) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.findById(poId, documentId), "Document metadata retrieved"));
    }

    @GetMapping("/{documentId}/download")
    public ResponseEntity<Resource> download(
            @PathVariable Long poId, @PathVariable Long documentId) {
        PurchaseOrderDocumentService.DocumentDownload download =
                service.download(poId, documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(download.fileName())
                                .build().toString())
                .body(download.resource());
    }
}
