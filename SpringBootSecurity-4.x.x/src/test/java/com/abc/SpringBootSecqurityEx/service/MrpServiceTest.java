package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.InventoryDtos;
import com.abc.SpringBootSecqurityEx.entity.InventoryItem;
import com.abc.SpringBootSecqurityEx.entity.MrpRun;
import com.abc.SpringBootSecqurityEx.entity.Part;
import com.abc.SpringBootSecqurityEx.repository.InventoryItemRepository;
import com.abc.SpringBootSecqurityEx.repository.MrpRunRepository;
import com.abc.SpringBootSecqurityEx.repository.PartRepository;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MrpServiceTest {
    private final Part part = Part.builder().id(10L).partCode("PART-1").name("Part 1").uom("EA").build();

    @Test
    void netsReservedStockAndCombinesDuplicateDemandLinesByPartIdentity() {
        InventoryItem available = InventoryItem.builder().part(part).warehouse("WH-1")
                .onHand(new BigDecimal("10")).reserved(new BigDecimal("3")).status("AVAILABLE").build();
        InventoryItem quarantined = InventoryItem.builder().part(part).warehouse("WH-1")
                .onHand(new BigDecimal("50")).reserved(BigDecimal.ZERO).status("QUARANTINE").build();
        PartRepository parts = proxy(PartRepository.class, (method, args) -> Optional.of(part));
        InventoryItemRepository items = proxy(InventoryItemRepository.class, (method, args) ->
                "findByPart_Id".equals(method) ? List.of(available, quarantined) : unexpected(method));
        MrpRunRepository runs = proxy(MrpRunRepository.class, (method, args) ->
                "save".equals(method) ? args[0] : unexpected(method));

        MrpService service = new MrpService(items, runs, new PartLookupService(parts));
        InventoryDtos.MrpRequest request = new InventoryDtos.MrpRequest(LocalDate.of(2026, 10, 30), List.of(
                new InventoryDtos.MrpDemandLine("PART-1", new BigDecimal("6"), BigDecimal.ONE),
                new InventoryDtos.MrpDemandLine("PART-1", new BigDecimal("4"), BigDecimal.ONE)));

        List<InventoryDtos.MrpResultResponse> result = service.calculate(request);

        assertEquals(1, result.size());
        assertEquals(new BigDecimal("10"), result.get(0).grossRequirement());
        assertEquals(new BigDecimal("7"), result.get(0).onHand());
        assertEquals(new BigDecimal("2"), result.get(0).scheduledReceipts());
        assertEquals(new BigDecimal("1"), result.get(0).netShortage());
        assertEquals("ORDER", result.get(0).action());
        assertEquals(10L, result.get(0).partId());
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Invocation invocation) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) return method.invoke(invocation, args);
            return invocation.call(method.getName(), args);
        });
    }

    private static Object unexpected(String method) {
        throw new UnsupportedOperationException(method);
    }

    @FunctionalInterface
    private interface Invocation {
        Object call(String method, Object[] args) throws Throwable;
    }
}
