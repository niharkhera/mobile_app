package com.example.subtracker.parser

import android.graphics.BitmapFactory
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.subtracker.model.BillingCycle
import com.example.subtracker.ocr.OcrProcessor
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

private const val TAG = "ScreenshotAccuracy"

/**
 * Runs the REAL pipeline (OcrProcessor -> SubscriptionParser) against a labeled set of
 * screenshots and reports per-field accuracy - this is Planning step 15's "hand-labeled
 * precision/recall check," since no official ML Kit benchmark exists for this task.
 *
 * IMPORTANT LIMITATION: the dataset below (assets/screenshots/) is our own generated mock
 * cards, not real subscription app screenshots. They're useful as an automated regression
 * check (catches a real breakage immediately) but are NOT a substitute for testing on real
 * screenshots - our mock cards are cleaner/more uniform than what ML Kit will see from an
 * actual Netflix/Spotify/etc. app. To extend this into the real measurement the plan calls
 * for: add real screenshots to assets/screenshots/, add matching entries to
 * ground_truth.json (name: null if the service isn't in SubscriptionParser's known-service
 * list), and this test picks them up automatically - no code change needed.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotAccuracyTest {

    private data class GroundTruth(
        val file: String,
        val name: String?,
        val cost: Double,
        val currency: String,
        val billingCycle: BillingCycle,
        val renewalDate: LocalDate
    )

    @Test
    fun reportAccuracyOnLabeledScreenshots() = runBlocking {
        // The .assets folder is part of the TEST apk, not the app-under-test - so we need
        // the instrumentation's own context, not targetContext (that's the app being tested).
        val assets = InstrumentationRegistry.getInstrumentation().context.assets

        val json = assets.open("screenshots/ground_truth.json").bufferedReader().use { it.readText() }
        val array = JSONArray(json)
        val cases = (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            GroundTruth(
                file = obj.getString("file"),
                name = if (obj.isNull("name")) null else obj.getString("name"),
                cost = obj.getDouble("cost"),
                currency = obj.getString("currency"),
                billingCycle = BillingCycle.valueOf(obj.getString("billingCycle")),
                renewalDate = LocalDate.parse(obj.getString("renewalDate"))
            )
        }

        val ocrProcessor = OcrProcessor()
        val parser = SubscriptionParser()

        var nameCorrect = 0
        var costCorrect = 0
        var currencyCorrect = 0
        var cycleCorrect = 0
        var dateCorrect = 0

        for (case in cases) {
            val bitmap = assets.open("screenshots/${case.file}").use { BitmapFactory.decodeStream(it) }
            val rawText = ocrProcessor.extractText(bitmap)
            val parsed = parser.parse(rawText)

            val nameOk = parsed.name == case.name
            val costOk = parsed.cost != null && Math.abs(parsed.cost - case.cost) < 0.01
            val currencyOk = parsed.currency == case.currency
            val cycleOk = parsed.billingCycle == case.billingCycle
            val dateOk = parsed.renewalDate == case.renewalDate

            if (nameOk) nameCorrect++
            if (costOk) costCorrect++
            if (currencyOk) currencyCorrect++
            if (cycleOk) cycleCorrect++
            if (dateOk) dateCorrect++

            Log.i(TAG, "${case.file}: name=$nameOk cost=$costOk currency=$currencyOk cycle=$cycleOk date=$dateOk " +
                "(got name=${parsed.name}, cost=${parsed.cost}, currency=${parsed.currency}, cycle=${parsed.billingCycle}, date=${parsed.renewalDate})")
        }

        val total = cases.size
        val report = """
            |Screenshot accuracy report (n=$total, mock dataset - see class doc for real-screenshot limitation):
            |  name:         $nameCorrect/$total (${"%.0f".format(100.0 * nameCorrect / total)}%)
            |  cost:         $costCorrect/$total (${"%.0f".format(100.0 * costCorrect / total)}%)
            |  currency:     $currencyCorrect/$total (${"%.0f".format(100.0 * currencyCorrect / total)}%)
            |  billingCycle: $cycleCorrect/$total (${"%.0f".format(100.0 * cycleCorrect / total)}%)
            |  renewalDate:  $dateCorrect/$total (${"%.0f".format(100.0 * dateCorrect / total)}%)
        """.trimMargin()
        Log.i(TAG, report)
        println(report)

        parser.close()

        // Lenient sanity thresholds - this catches a real breakage (e.g. ML Kit API change)
        // without being brittle about single edge cases. Scales with the dataset size (a fixed
        // "total - 1" tolerance was fine at n=6 but became an unintentionally strict ~92% bar
        // once the set grew to n=13+) - allow up to ~15% misses, minimum 1, on each field.
        val allowedMisses = maxOf(1, (total * 0.15).toInt())
        assertTrue("Cost extraction accuracy too low: $costCorrect/$total", costCorrect >= total - allowedMisses)
        assertTrue("Currency extraction accuracy too low: $currencyCorrect/$total", currencyCorrect >= total - allowedMisses)
        assertTrue("Billing cycle accuracy too low: $cycleCorrect/$total", cycleCorrect >= total - allowedMisses)
        assertTrue("Date extraction accuracy too low: $dateCorrect/$total", dateCorrect >= total - allowedMisses)
    }
}
