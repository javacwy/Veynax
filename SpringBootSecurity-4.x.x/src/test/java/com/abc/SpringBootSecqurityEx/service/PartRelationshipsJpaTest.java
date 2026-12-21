package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.*;
import com.abc.SpringBootSecqurityEx.entity.*;
import com.abc.SpringBootSecqurityEx.repository.*;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PartRelationshipsJpaTest {
    private static SessionFactory sessionFactory;

    @BeforeAll
    static void createIsolatedJpaSchema() {
        Configuration configuration = new Configuration()
                .addAnnotatedClass(Part.class).addAnnotatedClass(VehicleModel.class)
                .addAnnotatedClass(BomRow.class).addAnnotatedClass(InventoryItem.class)
                .addAnnotatedClass(StockTransaction.class).addAnnotatedClass(Supplier.class)
                .addAnnotatedClass(PurchaseOrder.class).addAnnotatedClass(PurchaseOrderItem.class)
                .addAnnotatedClass(MrpRun.class).addAnnotatedClass(Inspection.class).addAnnotatedClass(Defect.class)
                .addAnnotatedClass(WorkOrder.class).addAnnotatedClass(WorkOrderOperation.class)
                .setProperty("hibernate.connection.driver_class", "org.h2.Driver")
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:part_relationships;DB_CLOSE_DELAY=-1")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.dialect", "org.hibernate.dialect.H2Dialect")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .setProperty("hibernate.show_sql", "false");
        sessionFactory = configuration.buildSessionFactory();
    }

    @AfterAll
    static void closeJpaSchema() {
        if (sessionFactory != null) sessionFactory.close();
    }

    @Test
    void catalogBomInventoryProcurementMrpQualityAndProductionUseSharedPartIds() {
        transaction(session -> {
            JpaRepositoryFactory repositories = new JpaRepositoryFactory(session);
            PartRepository parts = repositories.getRepository(PartRepository.class);
            BomRowRepository bomRows = repositories.getRepository(BomRowRepository.class);
            InventoryItemRepository inventoryItems = repositories.getRepository(InventoryItemRepository.class);
            StockTransactionRepository stockTransactions = repositories.getRepository(StockTransactionRepository.class);
            PurchaseOrderRepository purchaseOrders = repositories.getRepository(PurchaseOrderRepository.class);
            PurchaseOrderItemRepository purchaseOrderItems = repositories.getRepository(PurchaseOrderItemRepository.class);
            SupplierRepository suppliers = repositories.getRepository(SupplierRepository.class);
            MrpRunRepository mrpRuns = repositories.getRepository(MrpRunRepository.class);
            InspectionRepository inspections = repositories.getRepository(InspectionRepository.class);
            DefectRepository defects = repositories.getRepository(DefectRepository.class);
            VehicleModelRepository models = repositories.getRepository(VehicleModelRepository.class);
            WorkOrderRepository workOrders = repositories.getRepository(WorkOrderRepository.class);
            WorkOrderOperationRepository workOrderOperations = repositories.getRepository(WorkOrderOperationRepository.class);

            PartReferenceGuard referenceGuard = new PartReferenceGuard(bomRows, inventoryItems, stockTransactions,
                    purchaseOrderItems, mrpRuns, inspections, defects);
            PartService partService = new PartService(parts, referenceGuard);
            EngineeringDtos.PartResponse parentResponse = partService.create(partRequest("PARENT"));
            EngineeringDtos.PartResponse componentResponse = partService.create(partRequest("COMPONENT"));
            assertNotNull(parentResponse.id());
            assertNotNull(componentResponse.id());
            assertEquals(0L, inventoryItems.count());
            assertEquals(0L, stockTransactions.count());
            assertThrows(IllegalStateException.class, () -> partService.create(partRequest("component")));

            Part parent = parts.findById(parentResponse.id()).orElseThrow();
            Part component = parts.findById(componentResponse.id()).orElseThrow();
            EngineeringDtos.PartResponse updated = partService.update(component.getId(),
                    new EngineeringDtos.PartRequest("IGNORED", "Updated Component", "Unique description", "EA",
                            null, null, null, "ACTIVE"));
            assertEquals(component.getId(), updated.id());
            assertEquals(component.getPartCode(), updated.partCode());
            assertEquals(1, parts.search("unique description", "PURCHASED", "ACTIVE",
                    PageRequest.of(0, 10)).getTotalElements());

            VehicleModel model = models.save(VehicleModel.builder().modelCode("MODEL-1").modelName("Model")
                    .brand("Brand").status("ACTIVE").build());
            BomService bomService = new BomService(bomRows, parts, models);
            EngineeringDtos.BomRowResponse componentRow = bomService.create(bomRequest("PARENT", "COMPONENT"));
            EngineeringDtos.BomRowResponse modelRow = bomService.create(bomRequest("MODEL-1", "PARENT"));
            assertEquals(parent.getId(), componentRow.parentPartId());
            assertEquals(component.getId(), componentRow.componentPartId());
            assertEquals(model.getId(), modelRow.parentModelId());
            assertEquals(parent.getId(), modelRow.componentPartId());
            assertEquals(parent.getId(), bomRows.findByParentModelCode("MODEL-1").get(0).getComponentPart().getId());

            PartLookupService partLookup = new PartLookupService(parts);
            InventoryService inventoryService = new InventoryService(inventoryItems, stockTransactions, partLookup, parts);
            var adjustment = inventoryService.adjust(new InventoryDtos.StockAdjustRequest(component.getPartCode(),
                    "WH-1", "LOT-1", BigDecimal.TEN, "RECEIPT", "COUNT", "COUNT-1", null));
            assertEquals(component.getId(), adjustment.partId());
            assertEquals(component.getId(), inventoryItems.findAll().get(0).getPart().getId());
            assertEquals(component.getId(), stockTransactions.findAll().get(0).getPart().getId());
            assertThrows(jakarta.persistence.EntityNotFoundException.class,
                    () -> inventoryService.adjust(new InventoryDtos.StockAdjustRequest("MISSING", "WH-1", null,
                            BigDecimal.ONE, "RECEIPT", null, null, null)));

            suppliers.save(Supplier.builder().code("SUP-1").company("Supplier").status("ACTIVE").build());
            PurchaseOrderService purchaseOrderService = new PurchaseOrderService(purchaseOrders, inventoryService,
                    suppliers, parts, event -> { });
            var po = purchaseOrderService.create(new SupplyChainDtos.PurchaseOrderRequest("PO-1", "SUP-1",
                    LocalDate.now(), "USD", null, null,
                    List.of(new SupplyChainDtos.PoItemRequest(component.getPartCode(), "Catalog item", 2,
                            BigDecimal.TEN))));
            assertEquals(component.getId(), po.items().get(0).partId());
            assertEquals(component.getId(), purchaseOrderItems.findAll().get(0).getPart().getId());
            purchaseOrderService.transition(po.id(), new SupplyChainDtos.StatusTransitionRequest("SUBMITTED", null));
            purchaseOrderService.transition(po.id(), new SupplyChainDtos.StatusTransitionRequest("APPROVED", null));
            purchaseOrderService.transition(po.id(), new SupplyChainDtos.StatusTransitionRequest("ISSUED", null));
            purchaseOrderService.receive(po.id(), new SupplyChainDtos.ReceiveRequest("WH-2", null));
            assertTrue(inventoryItems.findByPart_Id(component.getId()).stream().anyMatch(i -> "WH-2".equals(i.getWarehouse())));
            assertTrue(stockTransactions.findByPart_IdOrderByCreatedAtDesc(component.getId()).stream()
                    .anyMatch(t -> "PO".equals(t.getReferenceType()) && "PO-1".equals(t.getReferenceId())));

            MrpService mrpService = new MrpService(inventoryItems, mrpRuns, partLookup);
            var mrp = mrpService.calculate(new InventoryDtos.MrpRequest(LocalDate.now(), List.of(
                    new InventoryDtos.MrpDemandLine(component.getPartCode(), BigDecimal.ONE, BigDecimal.ZERO))));
            assertEquals(component.getId(), mrp.get(0).partId());
            assertEquals(component.getId(), mrpRuns.findAll().get(0).getPart().getId());

            InspectionService inspectionService = new InspectionService(inspections, defects, partLookup);
            var inspection = inspectionService.record(new QualityDtos.InspectionRequest("INSP-1", "INCOMING",
                    null, component.getPartCode(), null, "Inspector", "FAIL", null));
            assertEquals(component.getId(), inspection.partId());
            assertEquals(component.getId(), inspections.findAll().get(0).getPart().getId());
            assertEquals(component.getId(), defects.findAll().get(0).getPart().getId());

            WorkOrderService workOrderService = new WorkOrderService(workOrders, workOrderOperations, bomRows, inventoryItems);
            var materialCheck = workOrderService.checkMaterials("MODEL-1", 1);
            assertEquals(component.getId(), materialCheck.materials().get(0).partId());
            assertTrue(materialCheck.materials().get(0).sufficient());

            assertThrows(IllegalStateException.class, () -> partService.delete(component.getId()));
            return null;
        });
    }

    @Test
    void databaseForeignKeysRejectUnknownPartReferences() {
        assertThrows(RuntimeException.class, () -> transaction(session -> {
            Part missing = session.getReference(Part.class, 987654L);
            session.persist(InventoryItem.builder().part(missing).warehouse("WH-1")
                    .onHand(BigDecimal.ZERO).reserved(BigDecimal.ZERO).build());
            session.flush();
            return null;
        }));
    }

    private static EngineeringDtos.PartRequest partRequest(String code) {
        return new EngineeringDtos.PartRequest(code, "Part " + code, "Description " + code,
                "EA", "PURCHASED", null, null, "DRAFT");
    }

    private static EngineeringDtos.BomRowRequest bomRequest(String parent, String component) {
        return new EngineeringDtos.BomRowRequest(parent, component, BigDecimal.ONE, BigDecimal.ZERO,
                false, 1, null, null, null);
    }

    private static <T> T transaction(java.util.function.Function<Session, T> operation) {
        try (Session session = sessionFactory.openSession()) {
            var tx = session.beginTransaction();
            try {
                T result = operation.apply(session);
                tx.commit();
                return result;
            } catch (RuntimeException ex) {
                if (tx.isActive()) tx.rollback();
                throw ex;
            }
        }
    }
}
