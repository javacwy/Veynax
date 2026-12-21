package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.AuditEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    @Query("select e from AuditEvent e where " +
            "(:actor is null or lower(e.actor) like lower(concat('%', :actor, '%'))) and " +
            "(:entityType is null or lower(e.entityType) = lower(:entityType)) and " +
            "(:action is null or lower(e.action) = lower(:action)) and " +
            "(:fromTime is null or e.occurredAt >= :fromTime) and " +
            "(:toTime is null or e.occurredAt <= :toTime)")
    Page<AuditEvent> search(@Param("actor") String actor, @Param("entityType") String entityType,
                            @Param("action") String action, @Param("fromTime") Instant fromTime,
                            @Param("toTime") Instant toTime, Pageable pageable);
}
