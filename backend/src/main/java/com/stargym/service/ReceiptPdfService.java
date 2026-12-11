package com.stargym.service;

import com.stargym.entity.*;
import com.stargym.exception.BusinessException;
import com.stargym.exception.NotFoundException;
import com.stargym.repository.PaymentRepository;
import com.stargym.security.SecurityUtils;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

/** Builds the PDF receipt of a CONFIRMED payment (a QR scan alone never creates a Payment row, so never a receipt). */
@Service
public class ReceiptPdfService {
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("d MMM yyyy, hh:mm a");
    private static final Color BRAND = new Color(0x0F, 0x76, 0x6E);

    private final PaymentRepository payments;
    private final SettingsService settings;

    public ReceiptPdfService(PaymentRepository payments, SettingsService settings) {
        this.payments = payments;
        this.settings = settings;
    }

    /** Owner: any receipt. Staff: only payments they collected. */
    @Transactional(readOnly = true)
    public byte[] forStaff(Long paymentId) {
        Payment p = find(paymentId);
        if (!SecurityUtils.isOwner() && !SecurityUtils.currentUsername().equals(p.getCollectedBy())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "You can only view receipts of payments you collected");
        }
        return render(p);
    }

    /** A member can only download receipts of their own payments. */
    @Transactional(readOnly = true)
    public byte[] forMember(Long paymentId, Long memberId) {
        Payment p = find(paymentId);
        if (!p.getMember().getId().equals(memberId)) throw new NotFoundException("Payment not found");
        return render(p);
    }

    /** Internal use (email attachment). Callers must already be trusted. */
    @Transactional(readOnly = true)
    public byte[] buildById(Long paymentId) { return render(find(paymentId)); }

    private Payment find(Long id) { return payments.findById(id).orElseThrow(() -> new NotFoundException("Payment not found")); }

    byte[] render(Payment p) {
        Membership ms = p.getMembership();
        Member m = p.getMember();
        GymSettings g = settings.get();
        boolean refund = p.getType() == PaymentType.REFUND;
        String status = refund ? "REFUNDED" : (ms.getPendingAmount().signum() > 0 ? "PARTIALLY PAID" : "PAID");

        try {
            Document doc = new Document(PageSize.A4, 48, 48, 48, 48);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font h1 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, BRAND);
            Font small = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
            Font title = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, Color.BLACK);

            doc.add(new Paragraph(g.getGymName(), h1));
            StringBuilder contact = new StringBuilder();
            if (g.getAddress() != null) contact.append(g.getAddress()).append("  ");
            if (g.getContactPhone() != null) contact.append("Phone: ").append(g.getContactPhone()).append("  ");
            if (g.getContactEmail() != null) contact.append("Email: ").append(g.getContactEmail());
            if (contact.length() > 0) doc.add(new Paragraph(contact.toString(), small));
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph(refund ? "REFUND NOTE" : "PAYMENT RECEIPT", title));
            doc.add(new Paragraph(" "));

            PdfPTable t = new PdfPTable(new float[]{38f, 62f});
            t.setWidthPercentage(100);
            row(t, "Receipt No", p.getReceiptNo());
            row(t, "Payment ID", String.valueOf(p.getId()));
            row(t, "Payment date", p.getPaidAt().format(DT));
            row(t, "Member name", m.getFullName());
            row(t, "Member ID", m.getMemberCode());
            row(t, "Membership plan", ms.getPlan().getName());
            row(t, "Plan duration", ms.getPlan().getDurationValue() + " " + ms.getPlan().getDurationUnit().name().toLowerCase());
            row(t, "Membership start", String.valueOf(ms.getStartDate()));
            row(t, "Membership expiry", String.valueOf(ms.getEndDate()));
            row(t, refund ? "Amount refunded" : "Amount paid", "Rs. " + p.getAmount().toPlainString());
            row(t, "Payment method", p.getMethod().name());
            if (p.getTransactionRef() != null) row(t, "Transaction reference", p.getTransactionRef());
            row(t, "Verification", switch (p.getVerificationMode()) {
                case CASH_CONFIRMED -> "Cash received, confirmed by " + p.getVerifiedBy();
                case MANUAL -> "Manually verified by " + p.getVerifiedBy();
                case AUTOMATIC -> "Automatically verified by payment gateway";
            });
            row(t, "Plan total", "Rs. " + ms.getFinalAmount().toPlainString());
            row(t, "Total paid so far", "Rs. " + ms.getPaidAmount().toPlainString());
            row(t, "Pending balance", "Rs. " + ms.getPendingAmount().toPlainString());
            row(t, "Payment status", status);
            doc.add(t);

            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("This is a computer-generated receipt. It is issued only after the payment was verified.", small));
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not generate the receipt PDF");
        }
    }

    private static void row(PdfPTable t, String label, String value) {
        Font lf = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.GRAY);
        Font vf = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
        t.addCell(cell(label, lf));
        t.addCell(cell(value == null ? "-" : value, vf));
    }

    private static PdfPCell cell(String text, Font f) {
        PdfPCell c = new PdfPCell(new Phrase(text, f));
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderColor(Color.LIGHT_GRAY);
        c.setPadding(7f);
        c.setHorizontalAlignment(Element.ALIGN_LEFT);
        return c;
    }
}
