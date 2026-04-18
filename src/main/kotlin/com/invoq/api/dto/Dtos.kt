package com.invoq.api.dto
import jakarta.validation.constraints.*
import java.math.BigDecimal

data class InvoiceRequest(

    @field:NotBlank
    @field:Size(max = 100) val freelancerName: String,

    @field:NotBlank
    @field:Size(min = 2, max = 2)
    @field:Size(max = 2) val freelancerCountry: String,

    @field:NotBlank
    @field:Size(max = 100) val clientName: String,

    @field:Email
    @field:NotBlank
    @field:Email @field:Size(max = 100) val clientEmail: String,

    @field:NotBlank
    @field:Size(min = 2, max = 2)
    val clientCountry: String,

    val clientVatNumber: String?,

    @field:NotBlank
    @field:Size(max = 500) val serviceDescription: String,

    @field:DecimalMin("0.0", inclusive = false)
    val amount: BigDecimal


)



data class InvoiceResponse(
    val pdfBase64: String,
    val vatAmount: BigDecimal,
    val vatRate: BigDecimal,
    val vatNote: String,
    val totalAmount: BigDecimal,
    val previewSubject: String,
    val previewBody: String
)



data class SendEmailRequest(
    val senderName: String,

    @field:Email
    @field:NotBlank
    val senderEmail: String,

    @field:Email
    @field:NotBlank
    val toEmail: String,

    @field:NotBlank
    val subject: String,

    @field:NotBlank
    val body: String,

    @field:NotBlank
    val pdfBase64: String
)
