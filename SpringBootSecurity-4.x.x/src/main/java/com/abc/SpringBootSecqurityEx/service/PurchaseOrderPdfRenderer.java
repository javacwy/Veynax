package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.entity.PurchaseOrder;
import com.abc.SpringBootSecqurityEx.entity.PurchaseOrderItem;
import com.abc.SpringBootSecqurityEx.entity.Supplier;
import com.lowagie.text.*;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Renders the VEYNAX purchase order PDF from persisted order data.
 *
 * The order total is the value stored by the backend - this renderer never
 * recalculates authoritative financial amounts.
 */
@Component
public class PurchaseOrderPdfRenderer {

    private static final Color NAVY = new Color(16, 30, 51);
    private static final Color BLUE = new Color(37, 99, 235);
    private static final Color BORDER = new Color(227, 230, 235);
    private static final Color MUTED = new Color(91, 102, 117);
    private static final Color SOFT = new Color(246, 247, 249);

    private static final Font BRAND = new Font(Font.HELVETICA, 22, Font.BOLD, NAVY);
    private static final Font BRAND_SUB = new Font(Font.HELVETICA, 8, Font.BOLD, BLUE);
    private static final Font DOC_TITLE = new Font(Font.HELVETICA, 16, Font.BOLD, NAVY);
    private static final Font SECTION = new Font(Font.HELVETICA, 9, Font.BOLD, NAVY);
    private static final Font BODY = new Font(Font.HELVETICA, 9, Font.NORMAL, NAVY);
    private static final Font BODY_BOLD = new Font(Font.HELVETICA, 9, Font.BOLD, NAVY);
    private static final Font SMALL = new Font(Font.HELVETICA, 7.5f, Font.NORMAL, MUTED);
    private static final Font LABEL = new Font(Font.HELVETICA, 7.5f, Font.NORMAL, MUTED);
    private static final Font TABLE_HEAD = new Font(Font.HELVETICA, 8, Font.BOLD, Color.WHITE);
    private static final Font TOTAL = new Font(Font.HELVETICA, 11, Font.BOLD, NAVY);

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    public byte[] render(PurchaseOrder order, Supplier supplier) {
        Document document = new Document(PageSize.A4, 40, 40, 34, 56);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            PdfWriter writer = PdfWriter.getInstance(document, output);
            writer.setPageEvent(new FooterEvent(order.getPoNumber()));
            document.open();
            addHeader(document, order);
            addMeta(document, order);
            addSupplier(document, order, supplier);
            addItems(document, order);
            addTotals(document, order);
            addNotes(document, order);
            addSignatures(document);
        } catch (DocumentException exception) {
            throw new IllegalStateException(
                    "Could not render purchase order PDF", exception);
        } finally {
            document.close();
        }
        return output.toByteArray();
    }

    // ------------------------------------------------------------------
    // Sections
    // ------------------------------------------------------------------

    private void addHeader(Document document, PurchaseOrder order)
            throws DocumentException {
        PdfPTable header = new PdfPTable(2);
        header.setWidthPercentage(100);
        header.setWidths(new float[]{55, 45});

        PdfPCell left = borderless();
        left.addElement(new Paragraph("VEYNAX", BRAND));
        left.addElement(new Paragraph("FACTORY ERP · PROCUREMENT", BRAND_SUB));
        header.addCell(left);

        PdfPCell right = borderless();
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph title = new Paragraph("PURCHASE ORDER", DOC_TITLE);
        title.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(title);
        Paragraph number = new Paragraph(
                nullSafe(order.getPoNumber()),
                new Font(Font.HELVETICA, 11, Font.BOLD, BLUE));
        number.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(number);
        Paragraph status = new Paragraph(
                nullSafe(order.getStatus()) + " · " + nullSafe(order.getCurrency()),
                SMALL);
        status.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(status);
        header.addCell(right);
        document.add(header);

        PdfPTable rule = new PdfPTable(1);
        rule.setWidthPercentage(100);
        PdfPCell line = new PdfPCell();
        line.setFixedHeight(2f);
        line.setBackgroundColor(BLUE);
        line.setBorder(Rectangle.NO_BORDER);
        rule.addCell(line);
        document.add(spacer(10));
        document.add(rule);
        document.add(spacer(12));
    }

    private void addMeta(Document document, PurchaseOrder order)
            throws DocumentException {
        PdfPTable meta = new PdfPTable(6);
        meta.setWidthPercentage(100);
        meta.setWidths(new float[]{15, 20, 15, 18, 14, 18});
        addMetaPair(meta, "Order date", formatDate(order.getOrderDate()));
        addMetaPair(meta, "Status", nullSafe(order.getStatus()));
        addMetaPair(meta, "Currency", nullSafe(order.getCurrency()));
        addMetaPair(meta, "Supplier", nullSafe(order.getSupplierCode()));
        addMetaPair(meta, "Requested by", nullSafe(order.getRequestedBy()));
        addMetaPair(meta, "Source PR",
                order.getPurchaseRequisition() == null
                        ? "Direct order"
                        : order.getPurchaseRequisition().getRequisitionNumber());
        document.add(meta);
        document.add(spacer(14));
    }

    private void addSupplier(Document document, PurchaseOrder order,
                             Supplier supplier) throws DocumentException {
        document.add(sectionTitle("SUPPLIER"));
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(BORDER);
        cell.setBackgroundColor(SOFT);
        cell.setPadding(10);
        cell.addElement(new Paragraph(
                supplier == null ? nullSafe(order.getSupplierCode())
                        : supplier.getCompany(),
                BODY_BOLD));
        cell.addElement(new Paragraph(
                "Code: " + nullSafe(order.getSupplierCode()), BODY));
        if (supplier != null) {
            cell.addElement(new Paragraph(
                    "Contact: " + nullSafe(supplier.getContactEmail())
                            + " · " + nullSafe(supplier.getPhone()), SMALL));
            cell.addElement(new Paragraph(
                    "Country: " + nullSafe(supplier.getCountry())
                            + " · Category: " + nullSafe(supplier.getCategory()),
                    SMALL));
        }
        table.addCell(cell);
        document.add(table);
        document.add(spacer(14));
    }

    private void addItems(Document document, PurchaseOrder order)
            throws DocumentException {
        document.add(sectionTitle("ITEMS"));
        PdfPTable table = new PdfPTable(7);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{5, 16, 29, 9, 9, 15, 17});
        table.setHeaderRows(1);
        table.setSplitLate(true);

        addHeadCell(table, "#");
        addHeadCell(table, "Part code");
        addHeadCell(table, "Description");
        addHeadCell(table, "Qty");
        addHeadCell(table, "Unit");
        addHeadCell(table, "Unit price");
        addHeadCell(table, "Line total");

        int index = 1;
        BigDecimal itemsTotal = BigDecimal.ZERO;
        for (PurchaseOrderItem item : order.getItems()) {
            BigDecimal lineTotal = item.getUnitPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()));
            itemsTotal = itemsTotal.add(lineTotal);
            addBodyCell(table, String.valueOf(index++), Element.ALIGN_CENTER);
            addBodyCell(table, nullSafe(item.getPart().getPartCode()), Element.ALIGN_LEFT);
            addBodyCell(table, nullSafe(item.getDescription()), Element.ALIGN_LEFT);
            addBodyCell(table, String.valueOf(item.getQuantity()), Element.ALIGN_RIGHT);
            addBodyCell(table, nullSafe(item.getPart().getUom()), Element.ALIGN_CENTER);
            addBodyCell(table, amount(item.getUnitPrice()), Element.ALIGN_RIGHT);
            addBodyCell(table, amount(lineTotal), Element.ALIGN_RIGHT);
        }
        document.add(table);
        document.add(spacer(4));
        document.add(new Paragraph(
                "Line items total: " + money(itemsTotal, order.getCurrency()),
                SMALL));
        document.add(spacer(10));
    }

    private void addTotals(Document document, PurchaseOrder order)
            throws DocumentException {
        PdfPTable totals = new PdfPTable(2);
        totals.setWidthPercentage(45);
        totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totals.setWidths(new float[]{58, 42});

        PdfPCell label = new PdfPCell(new Phrase("TOTAL", TOTAL));
        label.setBorder(Rectangle.TOP);
        label.setBorderColor(NAVY);
        label.setPadding(6);
        totals.addCell(label);

        PdfPCell value = new PdfPCell(new Phrase(
                money(order.getTotalAmount(), order.getCurrency()), TOTAL));
        value.setHorizontalAlignment(Element.ALIGN_RIGHT);
        value.setBorder(Rectangle.TOP);
        value.setBorderColor(NAVY);
        value.setPadding(6);
        totals.addCell(value);
        document.add(totals);
        document.add(spacer(3));
        Paragraph note = new Paragraph(
                "The total is calculated and stored by the VEYNAX backend. "
                        + "Tax and discount are not part of the purchase order model.",
                SMALL);
        note.setAlignment(Element.ALIGN_RIGHT);
        document.add(note);
        document.add(spacer(14));
    }

    private void addNotes(Document document, PurchaseOrder order)
            throws DocumentException {
        if (order.getNotes() == null || order.getNotes().isBlank()) {
            return;
        }
        document.add(sectionTitle("NOTES"));
        document.add(new Paragraph(order.getNotes(), BODY));
        document.add(spacer(14));
    }

    private void addSignatures(Document document) throws DocumentException {
        PdfPTable signatures = new PdfPTable(3);
        signatures.setWidthPercentage(100);
        signatures.setWidths(new float[]{33, 33, 34});
        signatures.setSpacingBefore(24);
        for (String label : new String[]{
                "Prepared by", "Approved by", "Supplier acknowledgement"}) {
            PdfPCell cell = new PdfPCell();
            cell.setBorder(Rectangle.TOP);
            cell.setBorderColor(BORDER);
            cell.setPaddingTop(6);
            cell.setPaddingRight(14);
            cell.addElement(new Paragraph(label, LABEL));
            cell.addElement(new Paragraph(" ", SMALL));
            signatures.addCell(cell);
        }
        document.add(signatures);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Paragraph sectionTitle(String text) {
        Paragraph paragraph = new Paragraph(text, SECTION);
        paragraph.setSpacingAfter(5);
        return paragraph;
    }

    private void addMetaPair(PdfPTable table, String label, String value) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, LABEL));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setPaddingBottom(2);
        table.addCell(labelCell);
        PdfPCell valueCell = new PdfPCell(new Phrase(value, BODY_BOLD));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setPaddingBottom(2);
        table.addCell(valueCell);
    }

    private void addHeadCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, TABLE_HEAD));
        cell.setBackgroundColor(NAVY);
        cell.setPadding(6);
        cell.setBorderColor(NAVY);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        table.addCell(cell);
    }

    private void addBodyCell(PdfPTable table, String text, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, BODY));
        cell.setPadding(5);
        cell.setBorderColor(BORDER);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        table.addCell(cell);
    }

    private PdfPCell borderless() {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        return cell;
    }

    private Paragraph spacer(float height) {
        Paragraph paragraph = new Paragraph(" ");
        paragraph.setSpacingAfter(height);
        return paragraph;
    }

    private static String formatDate(LocalDate date) {
        return date == null ? "—" : DATE.format(date);
    }

    private static String amount(BigDecimal value) {
        return value == null ? "0.00"
                : value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String money(BigDecimal value, String currency) {
        String code = currency == null || currency.isBlank() ? "USD" : currency;
        BigDecimal amount = value == null ? BigDecimal.ZERO : value;
        return code + " " + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String nullSafe(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    /** Page footer with document identity and page number. */
    private static class FooterEvent extends PdfPageEventHelper {
        private final String poNumber;
        private final Instant generatedAt = Instant.now();

        FooterEvent(String poNumber) {
            this.poNumber = poNumber;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            String footer = "VEYNAX Factory ERP · Procurement · "
                    + poNumber + " · Generated "
                    + generatedAt.atZone(ZoneOffset.systemDefault())
                    .format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"))
                    + " · Page " + writer.getPageNumber();
            ColumnText.showTextAligned(
                    writer.getDirectContent(),
                    Element.ALIGN_CENTER,
                    new Phrase(footer,
                            new Font(Font.HELVETICA, 7, Font.NORMAL, MUTED)),
                    (document.left() + document.right()) / 2,
                    document.bottom() - 24, 0);
        }
    }
}
