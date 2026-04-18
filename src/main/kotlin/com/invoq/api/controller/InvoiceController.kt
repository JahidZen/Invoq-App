package com.invoq.api.controller

import com.github.benmanes.caffeine.cache.Caffeine
import com.invoq.api.dto.InvoiceRequest
import com.invoq.api.dto.InvoiceResponse
import com.invoq.api.dto.SendEmailRequest
import com.invoq.api.service.EmailService
import com.invoq.api.service.PdfService
import com.invoq.api.service.VatService
import io.github.bucket4j.Bandwidth
import io.github.bucket4j.Bucket
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.Duration
import java.util.concurrent.TimeUnit

@RestController
@RequestMapping("/api/invoice")
class InvoiceController(
    private val vatService: VatService,
    private val pdfService: PdfService,
    private val emailService: EmailService
) {

    private val cache = Caffeine.newBuilder()
        .expireAfterAccess(2, TimeUnit.HOURS)
        .maximumSize(10_000)
        .build<String, Bucket>()

    private fun resolveBucket(ip: String): Bucket {
        return cache.get(ip) {
            val limit = Bandwidth.builder()
                .capacity(3)
                .refillGreedy(3, Duration.ofHours(1))
                .build()
            Bucket.builder().addLimit(limit).build()
        }!!
    }

    private fun getClientIp(request: HttpServletRequest): String {
        val xfHeader = request.getHeader("X-Forwarded-For")
        return xfHeader?.split(",")?.firstOrNull()?.trim() ?: request.remoteAddr
    }

    @PostMapping("/generate")
    fun generate(@RequestBody @Valid req: InvoiceRequest): InvoiceResponse {
        val vatResult = vatService.calculateVat(
            req.freelancerCountry,                      // ← was missing entirely
            req.clientCountry,
            !req.clientVatNumber.isNullOrBlank(),
            req.amount
        )
        val pdfBase64 = pdfService.generateInvoiceBase64(req, vatResult)
        val total = req.amount + vatResult.vatAmount

        return InvoiceResponse(
            pdfBase64 = pdfBase64,
            vatAmount = vatResult.vatAmount,
            vatRate = vatResult.vatRate,
            vatNote = vatResult.note,
            totalAmount = total,
            previewSubject = "Invoice from ${req.freelancerName}",
            previewBody = "Hi ${req.clientName},\n\nPlease find attached the invoice for ${req.serviceDescription}.\nTotal due: €${total}.\n\nBest regards,\n${req.freelancerName}"
        )
    }

    @PostMapping("/send")
    fun sendEmail(
        @RequestBody @Valid req: SendEmailRequest,
        request: HttpServletRequest
    ): ResponseEntity<String> {
        val ip = getClientIp(request)
        val bucket = resolveBucket(ip)

        if (!bucket.tryConsume(1)) {
            return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)
                .body("Rate limit exceeded. Try again later.")
        }

        emailService.sendInvoiceEmail(req)
        return ResponseEntity.ok("Email sent successfully.")
    }
}