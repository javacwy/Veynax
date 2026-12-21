package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long>,
        org.springframework.data.jpa.repository.JpaSpecificationExecutor<PurchaseOrder> {
    boolean existsByPoNumber(String poNumber);

    boolean existsByPurchaseRequisitionId(Long requisitionId);

    Optional<PurchaseOrder> findByPurchaseRequisitionId(Long requisitionId);

    @Query("""
            select p.currency, coalesce(sum(p.totalAmount), 0)
            from PurchaseOrder p
            where (p.createdAt >= :from)
              and (p.createdAt < :to)
              and (:supplier is null or lower(p.supplierCode) = lower(cast(:supplier as string)))
              and (:currency = '' or p.currency = :currency)
              and (:status = '' or p.status = :status)
            group by p.currency order by p.currency
            """)
    java.util.List<Object[]> reportSumByCurrency(
            @Param("from") java.time.Instant from, @Param("to") java.time.Instant to,
            @Param("supplier") String supplier, @Param("currency") String currency,
            @Param("status") String status);

    @Query("""
            select p.supplierCode, coalesce(sum(p.totalAmount), 0)
            from PurchaseOrder p
            where (p.createdAt >= :from)
              and (p.createdAt < :to)
              and (:supplier is null or lower(p.supplierCode) = lower(cast(:supplier as string)))
              and (:currency = '' or p.currency = :currency)
              and (:status = '' or p.status = :status)
            group by p.supplierCode order by coalesce(sum(p.totalAmount), 0) desc
            """)
    java.util.List<Object[]> reportSumBySupplier(
            @Param("from") java.time.Instant from, @Param("to") java.time.Instant to,
            @Param("supplier") String supplier, @Param("currency") String currency,
            @Param("status") String status);

    @Query("""
            select p.status, count(p) from PurchaseOrder p
            where (p.createdAt >= :from)
              and (p.createdAt < :to)
              and (:supplier is null or lower(p.supplierCode) = lower(cast(:supplier as string)))
              and (:currency = '' or p.currency = :currency)
              and (:status = '' or p.status = :status)
            group by p.status order by p.status
            """)
    java.util.List<Object[]> reportCountByStatus(
            @Param("from") java.time.Instant from, @Param("to") java.time.Instant to,
            @Param("supplier") String supplier, @Param("currency") String currency,
            @Param("status") String status);

    @Query("""
            select function('to_char', p.createdAt, 'YYYY-MM'), p.currency,
                   coalesce(sum(p.totalAmount), 0)
            from PurchaseOrder p
            where (p.createdAt >= :from)
              and (p.createdAt < :to)
              and (:supplier is null or lower(p.supplierCode) = lower(cast(:supplier as string)))
              and (:currency = '' or p.currency = :currency)
              and (:status = '' or p.status = :status)
            group by function('to_char', p.createdAt, 'YYYY-MM'), p.currency
            order by 1
            """)
    java.util.List<Object[]> reportMonthlySpending(
            @Param("from") java.time.Instant from, @Param("to") java.time.Instant to,
            @Param("supplier") String supplier, @Param("currency") String currency,
            @Param("status") String status);

    @Query("""
            select coalesce(r.department.name, 'Direct'),
                   coalesce(sum(p.totalAmount), 0)
            from PurchaseOrder p
            left join p.purchaseRequisition r
            where (p.createdAt >= :from)
              and (p.createdAt < :to)
              and (:supplier is null or lower(p.supplierCode) = lower(cast(:supplier as string)))
              and (:currency = '' or p.currency = :currency)
              and (:status = '' or p.status = :status)
            group by r.department.name order by 2 desc
            """)
    java.util.List<Object[]> reportSumByDepartment(
            @Param("from") java.time.Instant from, @Param("to") java.time.Instant to,
            @Param("supplier") String supplier, @Param("currency") String currency,
            @Param("status") String status);

    @Query("""
            select count(p) from PurchaseOrder p
            where (p.createdAt >= :from)
              and (p.createdAt < :to)
              and (:supplier is null or lower(p.supplierCode) = lower(cast(:supplier as string)))
              and (:currency = '' or p.currency = :currency)
              and (:status = '' or p.status = :status)
            """)
    long reportCount(@Param("from") java.time.Instant from,
                     @Param("to") java.time.Instant to,
                     @Param("supplier") String supplier,
                     @Param("currency") String currency,
                     @Param("status") String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select po from PurchaseOrder po where po.id = :id")
    Optional<PurchaseOrder> findByIdForUpdate(@Param("id") Long id);
}
