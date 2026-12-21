package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.EngineeringDtos;
import com.abc.SpringBootSecqurityEx.entity.BomRow;
import com.abc.SpringBootSecqurityEx.entity.Part;
import com.abc.SpringBootSecqurityEx.repository.BomRowRepository;
import com.abc.SpringBootSecqurityEx.repository.PartRepository;
import com.abc.SpringBootSecqurityEx.repository.VehicleModelRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertThrows;

class BomServiceTest {
    private final Part partA = Part.builder().id(1L).partCode("A").name("A").uom("EA").build();
    private final Part partB = Part.builder().id(2L).partCode("B").name("B").uom("EA").build();

    @Test
    void rejectsMultiLevelCycles() {
        BomRow existing = BomRow.builder().id(1L).parentPart(partA).componentPart(partB).build();
        BomService service = service(List.of(existing), List.of());

        assertThrows(IllegalStateException.class, () -> service.create(request("B", "A", null, null)));
    }

    @Test
    void rejectsOverlappingEffectivityForTheSameComponent() {
        BomRow existing = BomRow.builder().id(1L).parentPart(partA).componentPart(partB)
                .effectiveFrom(LocalDate.of(2026, 1, 1)).effectiveTo(LocalDate.of(2026, 12, 31)).build();
        BomService service = service(List.of(existing), List.of(existing));

        assertThrows(IllegalStateException.class, () -> service.create(request("A", "B",
                LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1))));
    }

    private BomService service(List<BomRow> rowsForA, List<BomRow> rowsForB) {
        PartRepository parts = proxy(PartRepository.class, (method, args) -> {
            if ("findByPartCodeIgnoreCase".equals(method)) {
                return switch (((String) args[0]).toUpperCase()) {
                    case "A" -> Optional.of(partA);
                    case "B" -> Optional.of(partB);
                    default -> Optional.empty();
                };
            }
            throw new UnsupportedOperationException(method);
        });
        VehicleModelRepository models = proxy(VehicleModelRepository.class, (method, args) -> Optional.empty());
        BomRowRepository repository = proxy(BomRowRepository.class, (method, args) -> {
            if ("findByParentPartId".equals(method)) {
                long id = (Long) args[0];
                if (id == 1L) return rowsForA;
                if (id == 2L) return rowsForB;
                return List.of();
            }
            throw new UnsupportedOperationException(method);
        });
        return new BomService(repository, parts, models);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Invocation invocation) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) return method.invoke(invocation, args);
            return invocation.call(method.getName(), args);
        });
    }

    private EngineeringDtos.BomRowRequest request(String parent, String component, LocalDate from, LocalDate to) {
        return new EngineeringDtos.BomRowRequest(parent, component, BigDecimal.ONE, BigDecimal.ZERO,
                false, 1, from, to, null);
    }

    @FunctionalInterface
    private interface Invocation {
        Object call(String method, Object[] args) throws Throwable;
    }
}
