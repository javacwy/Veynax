package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.entity.Part;
import com.abc.SpringBootSecqurityEx.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PartReferenceGuard {
    private final BomRowRepository bomRows;
    private final InventoryItemRepository inventoryItems;
    private final StockTransactionRepository stockTransactions;
    private final PurchaseOrderItemRepository purchaseOrderItems;
    private final MrpRunRepository mrpRuns;
    private final InspectionRepository inspections;
    private final DefectRepository defects;

    public PartReferenceGuard(BomRowRepository bomRows, InventoryItemRepository inventoryItems,
                              StockTransactionRepository stockTransactions, PurchaseOrderItemRepository purchaseOrderItems,
                              MrpRunRepository mrpRuns, InspectionRepository inspections, DefectRepository defects) {
        this.bomRows = bomRows;
        this.inventoryItems = inventoryItems;
        this.stockTransactions = stockTransactions;
        this.purchaseOrderItems = purchaseOrderItems;
        this.mrpRuns = mrpRuns;
        this.inspections = inspections;
        this.defects = defects;
    }

    @Transactional(readOnly = true)
    public boolean isReferenced(Part part) {
        Long id = part.getId();
        return bomRows.existsByParentPart_Id(id) || bomRows.existsByComponentPart_Id(id)
                || inventoryItems.existsByPart_Id(id) || stockTransactions.existsByPart_Id(id)
                || purchaseOrderItems.existsByPart_Id(id) || mrpRuns.existsByPart_Id(id)
                || inspections.existsByPart_Id(id) || defects.existsByPart_Id(id);
    }
}
