package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.FactoryDashboardDtos;
import com.abc.SpringBootSecqurityEx.repository.*;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@Service
@Transactional(readOnly = true)
public class FactoryDashboardService {
    private final EntityManager entityManager;
    private final WorkOrderRepository workOrders;
    private final ProductionPlanRepository plans;
    private final VehicleModelRepository models;
    private final InspectionRepository inspections;
    private final NcrRepository ncrs;
    private final AssetRepository assets;
    private final ApprovalRequestRepository approvals;
    private final AuditEventRepository audit;

    public FactoryDashboardService(EntityManager entityManager, WorkOrderRepository workOrders,
            ProductionPlanRepository plans, VehicleModelRepository models, InspectionRepository inspections,
            NcrRepository ncrs, AssetRepository assets, ApprovalRequestRepository approvals, AuditEventRepository audit) {
        this.entityManager = entityManager; this.workOrders = workOrders; this.plans = plans;
        this.models = models; this.inspections = inspections; this.ncrs = ncrs; this.assets = assets;
        this.approvals = approvals; this.audit = audit;
    }

    public FactoryDashboardDtos.Snapshot kpis() {
        LocalDate today = LocalDate.now();
        long target = scalar("select coalesce(sum(p.quantity),0) from ProductionPlan p where :today between p.plannedStart and p.plannedFinish", today);
        Instant todayStart = today.atStartOfDay(ZoneId.systemDefault()).toInstant();
        Instant tomorrowStart = today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
        Long telemetryOutput = entityManager.createQuery("select coalesce(sum(t.outputCount),0) from ProductionTelemetryEvent t where t.occurredAt >= :from and t.occurredAt < :to", Long.class)
                .setParameter("from", todayStart).setParameter("to", tomorrowStart).getSingleResult();
        long produced = telemetryOutput == null ? 0 : telemetryOutput;
        long wip = scalar("select coalesce(sum(w.targetQuantity - w.producedQuantity),0) from WorkOrder w where w.status in ('RELEASED','IN_PROGRESS','PAUSED')", null);
        long inspectionCount = inspections.count();
        long passed = scalar("select count(i) from Inspection i where upper(i.result) = 'PASS'", null);
        long openNcr = scalar("select count(n) from NcrRecord n where upper(n.status) not in ('CLOSED','RESOLVED','VERIFIED')", null);
        long ready = scalar("select count(s) from SalesOrder s where upper(s.status) in ('ALLOCATED','READY_FOR_DISPATCH')", null);
        Map<String, Long> values = new LinkedHashMap<>();
        values.put("produced", produced); values.put("target", target); values.put("wip", wip);
        values.put("fpyPercent", inspectionCount == 0 ? 0L : Math.round(100.0 * passed / inspectionCount));
        values.put("openNcr", openNcr); values.put("readyToDispatch", ready);
        return new FactoryDashboardDtos.Snapshot(Instant.now(), values);
    }

    public FactoryDashboardDtos.Series modelPerformance() {
        List<FactoryDashboardDtos.Point> points = models.findAll().stream().map(model -> {
            long target = scalar("select coalesce(sum(p.quantity),0) from ProductionPlan p where p.modelCode = :code", model.getModelCode());
            long actual = scalar("select coalesce(sum(w.producedQuantity),0) from WorkOrder w where w.modelCode = :code", model.getModelCode());
            return new FactoryDashboardDtos.Point(model.getModelName(), actual, target);
        }).toList();
        return new FactoryDashboardDtos.Series(Instant.now(), points);
    }

    public FactoryDashboardDtos.Series lineStatus() {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createQuery("select w.lineCode, sum(w.producedQuantity), sum(w.targetQuantity) from WorkOrder w where w.lineCode is not null group by w.lineCode", Object[].class).getResultList();
        List<FactoryDashboardDtos.Point> points = rows.stream().map(row -> new FactoryDashboardDtos.Point(
                String.valueOf(row[0]), ((Number) row[1]).longValue(), ((Number) row[2]).longValue())).toList();
        return new FactoryDashboardDtos.Series(Instant.now(), points);
    }

    public FactoryDashboardDtos.Series qualitySummary() {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createQuery("select d.severity, count(d) from Defect d group by d.severity", Object[].class).getResultList();
        List<FactoryDashboardDtos.Point> points = rows.stream().map(row -> new FactoryDashboardDtos.Point(String.valueOf(row[0]), ((Number) row[1]).longValue(), 0)).toList();
        return new FactoryDashboardDtos.Series(Instant.now(), points);
    }

    public FactoryDashboardDtos.Snapshot maintenance() {
        Map<String, Long> values = new LinkedHashMap<>();
        values.put("equipmentDown", scalar("select count(a) from Asset a where upper(a.status) in ('OUT_OF_SERVICE','MAINTENANCE')", null));
        values.put("openDowntime", scalar("select count(d) from DowntimeEntry d where d.endTime is null", null));
        values.put("openMaintenanceOrders", scalar("select count(m) from MaintenanceWorkOrder m where upper(m.status) in ('SCHEDULED','IN_PROGRESS')", null));
        values.put("downtimeMinutes", scalar("select coalesce(sum(d.durationMin),0) from DowntimeEntry d", null));
        return new FactoryDashboardDtos.Snapshot(Instant.now(), values);
    }

    public List<FactoryDashboardDtos.Activity> activity() {
        return audit.search(null, null, null, null, null,
                        PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "occurredAt")))
                .map(event -> new FactoryDashboardDtos.Activity(event.getActor(), event.getAction(), event.getEntityType(), event.getSummary(), event.getOccurredAt()))
                .getContent();
    }

    public FactoryDashboardDtos.Snapshot approvals() {
        return new FactoryDashboardDtos.Snapshot(Instant.now(), Map.of("pending", (long) approvals.findByStatusIgnoreCase("PENDING", PageRequest.of(0, 1)).getTotalElements()));
    }

    private long scalar(String jpql, Object parameter) {
        var query = entityManager.createQuery(jpql, Long.class);
        if (parameter instanceof LocalDate date) query.setParameter("today", date);
        else if (parameter instanceof String code) query.setParameter("code", code);
        Long value = query.getSingleResult();
        return value == null ? 0 : value;
    }
}
