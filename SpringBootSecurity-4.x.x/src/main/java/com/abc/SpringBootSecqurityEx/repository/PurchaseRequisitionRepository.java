package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.PurchaseRequisition;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PurchaseRequisitionRepository
        extends JpaRepository<PurchaseRequisition, Long>,
        JpaSpecificationExecutor<PurchaseRequisition> {

    boolean existsByRequisitionNumber(String requisitionNumber);

    boolean existsByDepartmentId(Long departmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from PurchaseRequisition r where r.id = :id")
    Optional<PurchaseRequisition> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select r.status, count(r) from PurchaseRequisition r
            where (r.createdAt >= :from)
              and (r.createdAt < :to)
            group by r.status
            """)
    java.util.List<Object[]> reportCountByStatus(
            @Param("from") java.time.Instant from,
            @Param("to") java.time.Instant to);
}
