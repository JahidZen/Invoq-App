package com.invoq.api.service

import com.invoq.api.dto.InvoiceRequest
import org.springframework.stereotype.Service
import java.io.ByteArrayOutputStream
import java.util.Base64

import org.openpdf.text.*
import org.openpdf.text.pdf.PdfWriter

@Service
class PdfService {

    fun generateInvoiceBase64(
        req: InvoiceRequest,
        vatResult: VatResult
    ): String {

        val out = ByteArrayOutputStream()
        val document = Document()

        try {
            PdfWriter.getInstance(document, out)
            document.open()

            // Title
            val titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20f)
            document.add(Paragraph("INVOICE", titleFont))
            document.add(Paragraph(" "))

            // Parties
            document.add(Paragraph("From: ${req.freelancerName} (${req.freelancerCountry})"))
            document.add(Paragraph("To: ${req.clientName} (${req.clientCountry})"))

            if (!req.clientVatNumber.isNullOrBlank()) {
                document.add(Paragraph("Client VAT ID: ${req.clientVatNumber}"))
            }

            document.add(Paragraph(" "))
            document.add(Paragraph("Service: ${req.serviceDescription}"))

            // Financials
            document.add(Paragraph("Net Amount: €${req.amount}"))

            document.add(
                Paragraph(
                    "VAT: €${vatResult.vatAmount} (${vatResult.note})"
                )
            )

            val total = req.amount.add(vatResult.vatAmount)

            val totalFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14f)
            document.add(
                Paragraph("Total Due: €$total", totalFont)
            )

        } finally {
            document.close()
        }

        return Base64.getEncoder().encodeToString(out.toByteArray())
    }
}