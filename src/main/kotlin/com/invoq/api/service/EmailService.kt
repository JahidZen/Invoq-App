package com.invoq.api.service

import jakarta.mail.MessagingException
import jakarta.mail.util.ByteArrayDataSource
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.MailException
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import java.util.Base64
import com.invoq.api.dto.SendEmailRequest

@Service
class EmailService(private val mailSender: JavaMailSender) {

    private val logger = LoggerFactory.getLogger(EmailService::class.java)

    @Value("\${mail.from.address}")
    private lateinit var fromAddress: String

    @Value("\${mail.from.name}")
    private lateinit var fromName: String

    // Non-editable footer — always appended, never user-controlled
    private val emailFooter = """
        
        
        ---
        This invoice was sent via Invoq. You are receiving this because a freelancer used Invoq to send you an invoice.
        To report abuse, contact: abuse@invoq.com
    """.trimIndent()

    @Async
    fun sendInvoiceEmail(req: SendEmailRequest) {
        try {
            val message = mailSender.createMimeMessage()
            val helper = MimeMessageHelper(message, true, "UTF-8")

            helper.setFrom(fromAddress, fromName)
            helper.setTo(req.toEmail)
            helper.setSubject(req.subject)
            helper.setText(req.body + emailFooter, false) // footer always forced here

            val pdfBytes = Base64.getDecoder().decode(req.pdfBase64)
            val dataSource = ByteArrayDataSource(pdfBytes, "application/pdf")
            helper.addAttachment("Invoice.pdf", dataSource)

            mailSender.send(message)
            logger.info("Invoice email sent successfully to ${req.toEmail}")

        } catch (ex: MailException) {
            logger.error("Failed to send invoice email to ${req.toEmail}: ${ex.message}", ex)
            throw RuntimeException("Could not send invoice email to ${req.toEmail}", ex)
        } catch (ex: MessagingException) {
            logger.error("Email message error for ${req.toEmail}: ${ex.message}", ex)
            throw RuntimeException("Email message construction failed", ex)
        } catch (ex: IllegalArgumentException) {
            logger.error("Invalid Base64 PDF data: ${ex.message}", ex)
            throw IllegalArgumentException("Invalid PDF attachment data", ex)
        }
    }
}