package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.ApprovalRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface ApprovalRequestRepository extends JpaRepository<ApprovalRequest, Long> {
    Page<ApprovalRequest> findByStatusIgnoreCase(String status, Pageable pageable);
    Page<ApprovalRequest> findByStatusIgnoreCaseAndRequestedByNotIgnoreCase(String status, String requestedBy, Pageable pageable);
    long countByStatusIgnoreCase(String status);
    long countByStatusIgnoreCaseAndRequestedByNotIgnoreCase(String status, String requestedBy);
    java.util.Optional<ApprovalRequest> findFirstByTypeAndEntityTypeAndEntityIdAndStatusIgnoreCase(String type, String entityType, String entityId, String status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select a from ApprovalRequest a where a.id = :id")
    Optional<ApprovalRequest> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);
}
