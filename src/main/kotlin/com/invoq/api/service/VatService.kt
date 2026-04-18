package com.invoq.api.service

import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.math.RoundingMode

@Service
class VatService {

    private val euCountries = setOf(
        "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR",
        "DE", "GR", "HU", "IE", "IT", "LV", "LT", "LU", "MT", "NL",
        "PL", "PT", "RO", "SK", "SI", "ES", "SE"
    )

    // Simplified VAT rates (MVP)
    private val vatRates = mapOf(
        "SE" to BigDecimal("0.25"),
        "DE" to BigDecimal("0.19"),
        "FR" to BigDecimal("0.20"),
        "NL" to BigDecimal("0.21")
    )

    fun calculateVat(
        freelancerCountry: String,
        clientCountry: String,
        hasVatNumber: Boolean,
        amount: BigDecimal
    ): VatResult {

        val clientCountryCode = clientCountry.uppercase()
        val freelancerCountryCode = freelancerCountry.uppercase()

        val isEu = euCountries.contains(clientCountryCode)

        return when {

            // EU B2B → reverse charge
            isEu && hasVatNumber && clientCountryCode != freelancerCountryCode -> {
                VatResult(
                    vatAmount = BigDecimal.ZERO,
                    vatRate = BigDecimal.ZERO,
                    note = "Reverse Charge (0%)"
                )
            }

            // EU B2C or same country → apply VAT
            isEu -> {
                val rate = vatRates[freelancerCountryCode] ?: BigDecimal("0.20")
                val vatAmount = amount.multiply(rate).setScale(2, RoundingMode.HALF_UP)

                VatResult(
                    vatAmount = vatAmount,
                    vatRate = rate,
                    note = "VAT Applied (${rate.multiply(BigDecimal(100))}%)"
                )
            }

            // Outside EU
            else -> {
                VatResult(
                    vatAmount = BigDecimal.ZERO,
                    vatRate = BigDecimal.ZERO,
                    note = "Outside EU (0%)"
                )
            }
        }
    }
}

data class VatResult(
    val vatAmount: BigDecimal,
    val vatRate: BigDecimal,
    val note: String
)