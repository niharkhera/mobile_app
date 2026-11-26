package com.example.subtracker.export

import com.example.subtracker.data.Subscription
import com.example.subtracker.model.BillingCycle
import java.time.format.DateTimeFormatter

/**
 * Pure logic, no Android dependency (same pattern as SpendCalculator/ProjectionCalculator) -
 * the actual file write (ContentResolver + SAF Uri) lives in the UI layer, this just builds
 * the text. Column order/names match docs/sample_csv_export.csv exactly, so the sample shown
 * to the user during design is the real, final format.
 */
object CsvExporter {

    private val DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE

    fun toCsv(subscriptions: List<Subscription>): String {
        val header = "Name,Cost,Currency,Billing Cycle,Next Renewal Date"
        val rows = subscriptions.map { sub ->
            listOf(
                escape(sub.name),
                "%.2f".format(sub.cost),
                sub.currency,
                billingCycleLabel(sub.billingCycle),
                sub.renewalDate.format(DATE_FORMATTER)
            ).joinToString(",")
        }
        // Trailing newline so the last row isn't glued to EOF - matches what Excel/Sheets/
        // Numbers themselves write when exporting a CSV, and some parsers mis-read a file
        // without one.
        return (listOf(header) + rows).joinToString("\n") + "\n"
    }

    private fun billingCycleLabel(cycle: BillingCycle): String = when (cycle) {
        BillingCycle.MONTHLY -> "Monthly"
        BillingCycle.YEARLY -> "Yearly"
    }

    // Standard CSV escaping (RFC 4180): only quote a field that actually needs it - a bare
    // "Netflix" should stay exactly that, not become a wall of unnecessary quotes - and double
    // up any internal quote characters once it does.
    private fun escape(field: String): String {
        val needsQuoting = field.contains(',') || field.contains('"') || field.contains('\n')
        if (!needsQuoting) return field
        return "\"" + field.replace("\"", "\"\"") + "\""
    }
}
