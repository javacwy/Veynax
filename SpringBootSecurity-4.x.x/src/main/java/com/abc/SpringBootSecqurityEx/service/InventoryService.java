package com.abc.SpringBootSecqurityEx.service;


import com.abc.SpringBootSecqurityEx.dtos.InventoryDtos;
import com.abc.SpringBootSecqurityEx.entity.InventoryItem;
import com.abc.SpringBootSecqurityEx.entity.StockTransaction;
import com.abc.SpringBootSecqurityEx.repository.InventoryItemRepository;
import com.abc.SpringBootSecqurityEx.repository.StockTransactionRepository;
import com.abc.SpringBootSecqurityEx.repository.PartRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
public class InventoryService {

    private static final Set<String> OUTBOUND_TYPES = Set.of("ISSUE", "SCRAP");
    private static final Set<String> INBOUND_TYPES = Set.of("RECEIPT", "ADJUST");

    private final InventoryItemRepository itemRepository;
    private final StockTransactionRepository txnRepository;
    private final PartLookupService partLookup;
    private final PartRepository partRepository;

    public InventoryService(InventoryItemRepository itemRepository, StockTransactionRepository txnRepository,
                            PartLookupService partLookup, PartRepository partRepository) {
        this.itemRepository = itemRepository;
        this.txnRepository = txnRepository;
        this.partLookup = partLookup;
        this.partRepository = partRepository;
    }

    @Transactional(readOnly = true)
    public Page<InventoryDtos.InventoryItemResponse> findAll(Pageable pageable) {

        return itemRepository.findAll(pageable).map(this::toItemResponse);
    }

    @Transactional(readOnly = true)
    public List<InventoryDtos.StockTransactionResponse> findTransactions(String partCode) {
        var part = partLookup.requireByCode(partCode);
        return txnRepository.findByPart_IdOrderByCreatedAtDesc(part.getId()).stream().map(this::toTxnResponse).toList();
    }

    @Transactional
    public InventoryDtos.InventoryItemResponse adjust(InventoryDtos.StockAdjustRequest req) {
        String type = req.txnType().toUpperCase();
        var resolvedPart = partLookup.requireByCode(req.partCode());
        var part = partRepository.findPartForUpdateById(resolvedPart.getId())
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Part not found: " + req.partCode()));
        if (!OUTBOUND_TYPES.contains(type) && !INBOUND_TYPES.contains(type)) {
            throw new IllegalStateException("Unsupported transaction type: " + type);
        }
        InventoryItem item = itemRepository
                .findByPart_IdAndWarehouseAndLotNumber(part.getId(), req.warehouse(), req.lotNumber())
                .orElseGet(() -> InventoryItem.builder()
                        .part(part).warehouse(req.warehouse()).lotNumber(req.lotNumber())
                        .onHand(BigDecimal.ZERO).reserved(BigDecimal.ZERO).status("AVAILABLE").build());

        if ("QUARANTINE".equals(item.getStatus()) || "BLOCKED".equals(item.getStatus())) {
            throw new IllegalStateException("Stock is " + item.getStatus() + " and cannot be moved.");
        }

        BigDecimal signedQty = OUTBOUND_TYPES.contains(type) ? req.quantity().negate() : req.quantity();
        BigDecimal newOnHand = item.getOnHand().add(signedQty);
        if (newOnHand.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException("Insufficient stock: on hand " + item.getOnHand() + ", requested " + req.quantity());
        }
        item.setOnHand(newOnHand);

        // Immutable transaction log — append only
        txnRepository.save(StockTransaction.builder()
                .part(part).warehouse(req.warehouse()).txnType(type)
                .quantity(signedQty).referenceType(req.referenceType()).referenceId(req.referenceId())
                .remark(req.remark()).build());

        return toItemResponse(itemRepository.save(item));
    }

    private InventoryDtos.InventoryItemResponse toItemResponse(InventoryItem i) {
        return new InventoryDtos.InventoryItemResponse(i.getId(), i.getPart().getPartCode(), i.getWarehouse(), i.getLocation(),
                i.getLotNumber(), i.getSerialNumber(), i.getOnHand(), i.getReserved(),
                i.getOnHand().subtract(i.getReserved()), i.getStatus(), i.getCreatedAt(), i.getUpdatedAt(), i.getPart().getId());
    }

    private InventoryDtos.StockTransactionResponse toTxnResponse(StockTransaction t) {
        return new InventoryDtos.StockTransactionResponse(t.getId(), t.getPart().getPartCode(), t.getWarehouse(), t.getTxnType(),
                t.getQuantity(), t.getReferenceType(), t.getReferenceId(), t.getRemark(), t.getCreatedAt(), t.getPart().getId());
    }
}
