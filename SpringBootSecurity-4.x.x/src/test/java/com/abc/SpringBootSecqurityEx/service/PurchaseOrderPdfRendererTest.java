package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.entity.Part;
import com.abc.SpringBootSecqurityEx.entity.PurchaseOrder;
import com.abc.SpringBootSecqurityEx.entity.PurchaseOrderItem;
import com.abc.SpringBootSecqurityEx.entity.Supplier;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PurchaseOrderPdfRendererTest {

    @Test
    void rendersAVeynaxPdfFromPurchaseOrderData() {
        Part part = Part.builder()
                .id(1L).partCode("PART-001").name("Brake pad").uom("PCS")
                .category("PURCHASED").status("ACTIVE").build();
        PurchaseOrder order = PurchaseOrder.builder()
                .id(5L).poNumber("PO-2026-001").supplierCode("SUP-001")
                .orderDate(LocalDate.of(2026, 12, 15)).status("APPROVED")
                .currency("USD").requestedBy("mgr").approvedBy("admin")
                .notes("Deliver before shutdown").build();
        order.addItem(PurchaseOrderItem.builder()
                .id(1L).part(part).description("Brake pad").quantity(2)
                .unitPrice(new BigDecimal("25.50")).build());
        Supplier supplier = Supplier.builder()
                .code("SUP-001").company("Acme Components")
                .contactEmail("sales@acme.test").phone("+90 555 000 00 00")
                .country("TR").category("METAL").status("ACTIVE").build();

        byte[] pdf = new PurchaseOrderPdfRenderer().render(order, supplier);

        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 4, StandardCharsets.US_ASCII))
                .isEqualTo("%PDF");
    }
}
