package com.abc.SpringBootSecqurityEx.dtos;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class FactoryDashboardDtos {
    private FactoryDashboardDtos() {}
    public record Snapshot(Instant generatedAt, Map<String, Long> values) {}
    public record Series(Instant generatedAt, List<Point> points) {}
    public record Point(String label, long value, long target) {}
    public record Activity(String actor, String action, String entityType, String summary, Instant occurredAt) {}
}
