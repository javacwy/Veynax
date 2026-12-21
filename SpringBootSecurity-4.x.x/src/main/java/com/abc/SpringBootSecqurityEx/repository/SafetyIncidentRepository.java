package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.SafetyIncident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SafetyIncidentRepository extends JpaRepository<SafetyIncident, Long> {
    Page<SafetyIncident> findByTypeIgnoreCaseAndStatusIgnoreCase(String type, String status, Pageable pageable);
    Page<SafetyIncident> findByTypeIgnoreCase(String type, Pageable pageable);
    Page<SafetyIncident> findByStatusIgnoreCase(String status, Pageable pageable);
}
