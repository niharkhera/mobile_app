package com.example.subtracker.parser

import com.example.subtracker.model.BillingCycle
import com.google.mlkit.nl.entityextraction.DateTimeEntity
import com.google.mlkit.nl.entityextraction.EntityExtraction
import com.google.mlkit.nl.entityextraction.EntityExtractionParams
import com.google.mlkit.nl.entityextraction.EntityExtractor
import com.google.mlkit.nl.entityextraction.EntityExtractorOptions
import com.google.mlkit.nl.entityextraction.MoneyEntity
import kotlinx.coroutines.suspendCancellableCoroutine
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Dates/money: ML Kit Entity Extraction (on-device model, see docs/DECISIONS.md).
 * Service name/billing cycle: plain keyword matching - no entity extractor has a
 * "subscription brand" category, so this is our own domain-specific logic.
 * Anything not found stays null; the ConfirmEditScreen is where the user fills gaps in.
 */
class SubscriptionParser(
    entityExtractorFactory: () -> EntityExtractor = {
        EntityExtraction.getClient(EntityExtractorOptions.Builder(EntityExtractorOptions.ENGLISH).build())
    }
) {
    // Lazy on purpose: extractName/extractBillingCycle are plain string logic and get
    // unit-tested directly without ever touching this - constructing a real ML Kit
    // client eagerly would crash a plain JVM unit test (needs Android/Play Services).
    private val entityExtractorLazy = lazy(entityExtractorFactory)
    private val entityExtractor get() = entityExtractorLazy.value

    private val knownServices = listOf(
        "Netflix", "Spotify", "Amazon Prime", "Prime Video", "YouTube Premium",
        "Disney+", "Disney Plus", "Hulu", "Apple Music", "HBO Max", "Apple TV"
    )

    suspend fun parse(rawText: String): ParsedSubscription {
        val (renewalDate, cost, currency) = extractDateAndMoney(rawText)
        return ParsedSubscription(
            name = extractName(rawText),
            cost = cost,
            currency = currency,
            billingCycle = extractBillingCycle(rawText),
            renewalDate = renewalDate
        )
    }

    fun extractName(text: String): String? =
        knownServices.firstOrNull { text.contains(it, ignoreCase = true) }

    fun extractBillingCycle(text: String): BillingCycle? = when {
        Regex("year|annual", RegexOption.IGNORE_CASE).containsMatchIn(text) -> BillingCycle.YEARLY
        Regex("month", RegexOption.IGNORE_CASE).containsMatchIn(text) -> BillingCycle.MONTHLY
        else -> null
    }

    private suspend fun extractDateAndMoney(text: String): Triple<LocalDate?, Double?, String?> {
        downloadModelIfNeeded()
        val annotations = annotate(text)

        var renewalDate: LocalDate? = null
        var cost: Double? = null
        var currency: String? = null

        for (annotation in annotations) {
            for (entity in annotation.entities) {
                when (entity) {
                    is DateTimeEntity -> if (renewalDate == null) {
                        renewalDate = Instant.ofEpochMilli(entity.timestampMillis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                    }
                    is MoneyEntity -> if (cost == null) {
                        val fraction = entity.fractionalPart.takeIf { it >= 0 } ?: 0
                        cost = entity.integerPart + fraction / 100.0
                        currency = normalizeCurrency(entity.unnormalizedCurrency)
                    }
                }
            }
        }

        // ML Kit's English money-entity model has no rule for "₹"/"Rs." (see
        // docs/DECISIONS.md, "ML Kit INR gap") - it never emits a MoneyEntity for those,
        // so cost/currency stay null above. This fallback only runs when ML Kit found
        // nothing, so it can't override a value ML Kit already extracted correctly.
        if (cost == null) {
            extractRupeeAmount(text)?.let {
                cost = it
                currency = "INR"
            }
        }

        return Triple(renewalDate, cost, currency)
    }

    // On real devices, ML Kit's Text Recognition step (not just the entity-extraction model
    // above) misreads the "₹" glyph itself as a plain Latin "R" - confirmed on-device via the
    // OcrDebug logcat tag, e.g. "₹45,000.00" comes back as "R45,000.00". So a lone "R" at the
    // start of a line, directly followed by digits, is treated as the same signal as "₹"/"Rs.".
    fun extractRupeeAmount(text: String): Double? =
        Regex(
            """₹\s*([\d,]+(?:\.\d+)?)|Rs\.?\s*([\d,]+(?:\.\d+)?)|^R([\d,]+(?:\.\d+)?)""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
        )
            .find(text)
            ?.groupValues
            ?.drop(1)
            ?.firstOrNull { it.isNotEmpty() }
            ?.replace(",", "")
            ?.toDoubleOrNull()

    // ML Kit gives back whatever currency marker was actually in the text (a symbol or a
    // code) - normalized to a consistent ISO-style code so the schema stores one convention.
    fun normalizeCurrency(raw: String?): String = when (raw?.trim()) {
        "$", "US$", "USD" -> "USD"
        "€", "EUR" -> "EUR"
        "£", "GBP" -> "GBP"
        "₹", "INR", "Rs", "Rs." -> "INR"
        null, "" -> "USD"
        else -> raw.uppercase()
    }

    private suspend fun downloadModelIfNeeded() = suspendCancellableCoroutine<Unit> { cont ->
        entityExtractor.downloadModelIfNeeded()
            .addOnSuccessListener { cont.resumeWith(Result.success(Unit)) }
            .addOnFailureListener { error -> cont.resumeWith(Result.failure(error)) }
    }

    private suspend fun annotate(text: String) = suspendCancellableCoroutine { cont ->
        val params = EntityExtractionParams.Builder(text).build()
        entityExtractor.annotate(params)
            .addOnSuccessListener { annotations -> cont.resumeWith(Result.success(annotations)) }
            .addOnFailureListener { error -> cont.resumeWith(Result.failure(error)) }
    }

    fun close() {
        if (entityExtractorLazy.isInitialized()) entityExtractor.close()
    }
}
