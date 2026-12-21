package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.SupplyChainDtos;
import com.abc.SpringBootSecqurityEx.entity.PurchaseOrder;
import com.abc.SpringBootSecqurityEx.entity.PurchaseOrderDocument;
import com.abc.SpringBootSecqurityEx.entity.Supplier;
import com.abc.SpringBootSecqurityEx.repository.PurchaseOrderDocumentRepository;
import com.abc.SpringBootSecqurityEx.repository.PurchaseOrderRepository;
import com.abc.SpringBootSecqurityEx.repository.SupplierRepository;
import com.abc.SpringBootSecqurityEx.util.NotFoundException;
import org.springframework.core.io.Resource;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Generates versioned purchase order PDFs and serves them securely.
 *
 * Documents are immutable: regenerating creates a new version instead of
 * overwriting an issued file.
 */
@Service
public class PurchaseOrderDocumentService {
    private final PurchaseOrderRepository orderRepository;
    private final PurchaseOrderDocumentRepository documentRepository;
    private final SupplierRepository supplierRepository;
    private final PurchaseOrderPdfRenderer renderer;
    private final PurchaseOrderDocumentStorage storage;

    public PurchaseOrderDocumentService(
            PurchaseOrderRepository orderRepository,
            PurchaseOrderDocumentRepository documentRepository,
            SupplierRepository supplierRepository,
            PurchaseOrderPdfRenderer renderer,
            PurchaseOrderDocumentStorage storage) {
        this.orderRepository = orderRepository;
        this.documentRepository = documentRepository;
        this.supplierRepository = supplierRepository;
        this.renderer = renderer;
        this.storage = storage;
    }

    /** Renders a new immutable version of the purchase order PDF. */
    @Transactional
    public SupplyChainDtos.PurchaseOrderDocumentResponse generate(Long purchaseOrderId) {
        // Lock the order so concurrent generations cannot share a version.
        PurchaseOrder order = orderRepository.findByIdForUpdate(purchaseOrderId)
                .orElseThrow(() -> new NotFoundException(
                        "Purchase order not found: " + purchaseOrderId));
        Supplier supplier = supplierRepository
                .findByCodeIgnoreCase(order.getSupplierCode())
                .orElse(null);
        byte[] pdf = renderer.render(order, supplier);

        String storedName = UUID.randomUUID() + ".pdf";
        storage.store(storedName, pdf);
        int version = documentRepository.findMaxVersion(purchaseOrderId) + 1;
        PurchaseOrderDocument document = PurchaseOrderDocument.builder()
                .purchaseOrder(order)
                .fileName("VEYNAX_PO_" + sanitize(order.getPoNumber())
                        + "_v" + version + ".pdf")
                .storedName(storedName)
                .contentType("application/pdf")
                .fileSize(pdf.length)
                .version(version)
                .generatedBy(currentUserName())
                .generatedAt(Instant.now())
                .build();
        try {
            return toResponse(documentRepository.save(document));
        } catch (RuntimeException exception) {
            storage.delete(storedName);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<SupplyChainDtos.PurchaseOrderDocumentResponse> findAll(
            Long purchaseOrderId) {
        ensureOrderExists(purchaseOrderId);
        return documentRepository
                .findByPurchaseOrderIdOrderByVersionDesc(purchaseOrderId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SupplyChainDtos.PurchaseOrderDocumentResponse findById(
            Long purchaseOrderId, Long documentId) {
        return toResponse(getDocument(purchaseOrderId, documentId));
    }

    @Transactional(readOnly = true)
    public DocumentDownload download(Long purchaseOrderId, Long documentId) {
        PurchaseOrderDocument document = getDocument(purchaseOrderId, documentId);
        Resource resource = storage.load(document.getStoredName());
        return new DocumentDownload(
                document.getFileName(), document.getContentType(), resource);
    }

    private PurchaseOrderDocument getDocument(Long purchaseOrderId, Long documentId) {
        PurchaseOrderDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException(
                        "Purchase order document not found: " + documentId));
        if (!document.getPurchaseOrder().getId().equals(purchaseOrderId)) {
            throw new NotFoundException(
                    "Purchase order document not found: " + documentId);
        }
        return document;
    }

    private void ensureOrderExists(Long purchaseOrderId) {
        if (!orderRepository.existsById(purchaseOrderId)) {
            throw new NotFoundException(
                    "Purchase order not found: " + purchaseOrderId);
        }
    }

    private SupplyChainDtos.PurchaseOrderDocumentResponse toResponse(
            PurchaseOrderDocument document) {
        return new SupplyChainDtos.PurchaseOrderDocumentResponse(
                document.getId(), document.getPurchaseOrder().getId(),
                document.getPurchaseOrder().getPoNumber(), document.getFileName(),
                document.getContentType(), document.getFileSize(),
                document.getVersion(), document.getGeneratedBy(),
                document.getGeneratedAt());
    }

    private static String currentUserName() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "system" : authentication.getName();
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) return "ORDER";
        return value.replaceAll("[^A-Za-z0-9_-]", "-");
    }

    public record DocumentDownload(
            String fileName, String contentType, Resource resource) {}
}
