package com.udev.hotel.service;

import com.udev.hotel.domain.entity.Facture;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

final class InvoicePdf {
    private InvoicePdf() {}

    static void write(Facture invoice, OutputStream out) throws IOException {
        var booking = invoice.getReservation();
        try (var document = new PDDocument()) {
            var page = new PDPage();
            document.addPage(page);
            try (var text = new PDPageContentStream(document, page)) {
                text.beginText();
                text.newLineAtOffset(54, 710);
                text.setLeading(36);
                text.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 23);
                text.showText("Hostelo    /    Invoice #" + invoice.getId());
                text.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 13);
                text.newLine();
                text.showText("Issued " + invoice.getDateEmission() + "    |    Reservation #" + booking.getId());
                text.newLine();
                text.showText("Room " + booking.getChambre().getNumeroChambre() + "    |    "
                        + booking.getDateDebut() + " to " + booking.getDateFin());
                text.newLine();
                text.showText("Payment status    " + invoice.getEtatPaiement());
                text.newLine();
                text.showText(String.format(Locale.ROOT, "Total including extras    %.2f MAD", invoice.getMontantTotal()));
                text.endText();
            }
            document.save(out);
        }
    }
}
