package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.PurchaseOrderDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseOrderDocumentRepository
        extends JpaRepository<PurchaseOrderDocument, Long> {

    List<PurchaseOrderDocument> findByPurchaseOrderIdOrderByVersionDesc(Long purchaseOrderId);

    @Query("""
            select coalesce(max(d.version), 0) from PurchaseOrderDocument d
            where d.purchaseOrder.id = :poId
            """)
    int findMaxVersion(@Param("poId") Long purchaseOrderId);
}
