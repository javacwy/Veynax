package com.abc.SpringBootSecqurityEx.service;


import com.abc.SpringBootSecqurityEx.dtos.InventoryDtos;
import com.abc.SpringBootSecqurityEx.entity.InventoryItem;
import com.abc.SpringBootSecqurityEx.entity.MrpRun;
import com.abc.SpringBootSecqurityEx.entity.Part;
import com.abc.SpringBootSecqurityEx.repository.InventoryItemRepository;
import com.abc.SpringBootSecqurityEx.repository.MrpRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class MrpService {

    private final InventoryItemRepository itemRepository;
    private final MrpRunRepository mrpRunRepository;
    private final PartLookupService partLookup;

    public MrpService(InventoryItemRepository itemRepository, MrpRunRepository mrpRunRepository,
                      PartLookupService partLookup) {
        this.itemRepository = itemRepository;
        this.mrpRunRepository = mrpRunRepository;
        this.partLookup = partLookup;
    }

    @Transactional
    public List<InventoryDtos.MrpResultResponse> calculate(InventoryDtos.MrpRequest req) {
        String runNumber = "MRP-" + req.planDate().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-" + System.currentTimeMillis() % 10000;
        Map<Long, Demand> demandByPart = new LinkedHashMap<>();
        for (InventoryDtos.MrpDemandLine line : req.demand()) {
            Part part = partLookup.requireByCode(line.partCode());
            BigDecimal scheduled = line.scheduledReceipts() == null ? BigDecimal.ZERO : line.scheduledReceipts();
            demandByPart.merge(part.getId(), new Demand(part, line.grossRequirement(), scheduled),
                    (left, right) -> new Demand(left.part(), left.gross().add(right.gross()), left.receipts().add(right.receipts())));
        }
        List<InventoryDtos.MrpResultResponse> results = demandByPart.values().stream().map(line -> {
            BigDecimal usableStock = totalUsableStock(line.part());
            BigDecimal receipts = line.receipts();
            // Exclude reservations and unusable stock; combine duplicate demand lines before netting.
            BigDecimal net = line.gross().subtract(usableStock).subtract(receipts);
            String action = net.compareTo(BigDecimal.ZERO) > 0
                    ? (net.compareTo(line.gross().multiply(new BigDecimal("0.5"))) > 0 ? "EXPEDITE" : "ORDER")
                    : "NONE";
            MrpRun run = MrpRun.builder()
                    .runNumber(runNumber).planDate(req.planDate()).part(line.part())
                    .grossRequirement(line.gross()).onHand(usableStock).scheduledReceipts(receipts)
                    .netShortage(net.max(BigDecimal.ZERO)).action(action).build();
            mrpRunRepository.save(run);
            return new InventoryDtos.MrpResultResponse(runNumber, req.planDate(), line.part().getPartCode(), line.gross(),
                    usableStock, receipts, net, action, line.part().getId());
        }).toList();
        return results;
    }

    @Transactional(readOnly = true)
    public List<InventoryDtos.MrpResultResponse> findByRun(String runNumber) {
        return mrpRunRepository.findByRunNumberOrderByNetShortageDesc(runNumber).stream()
                .map(r -> new InventoryDtos.MrpResultResponse(r.getRunNumber(), r.getPlanDate(), r.getPart().getPartCode(),
                        r.getGrossRequirement(), r.getOnHand(), r.getScheduledReceipts(), r.getNetShortage(), r.getAction(),
                        r.getPart().getId()))
                .toList();
    }

    private BigDecimal totalUsableStock(Part part) {
        return itemRepository.findByPart_Id(part.getId()).stream()
                .filter(i -> "AVAILABLE".equals(i.getStatus()))
                .map(i -> i.getOnHand().subtract(i.getReserved()).max(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private record Demand(Part part, BigDecimal gross, BigDecimal receipts) {}
}
