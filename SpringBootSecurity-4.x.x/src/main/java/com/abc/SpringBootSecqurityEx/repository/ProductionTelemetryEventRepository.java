package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.ProductionTelemetryEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;

public interface ProductionTelemetryEventRepository extends JpaRepository<ProductionTelemetryEvent, Long> {
    Page<ProductionTelemetryEvent> findByLineCodeAndOccurredAtBetween(String lineCode, Instant from, Instant to, Pageable pageable);
    Page<ProductionTelemetryEvent> findByOccurredAtBetween(Instant from, Instant to, Pageable pageable);
    Page<ProductionTelemetryEvent> findByLineCode(String lineCode, Pageable pageable);
}
