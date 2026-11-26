package com.example.subtracker.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.subtracker.MainActivity
import com.example.subtracker.R
import com.example.subtracker.data.Subscription
import com.example.subtracker.model.BillingCycle
import com.example.subtracker.stats.CurrencyConverter
import com.example.subtracker.stats.formatMoney
import com.example.subtracker.ui.theme.AccentBlue
import com.example.subtracker.ui.theme.BadgeHues
import android.graphics.Color as AndroidColor

private const val CHANNEL_ID = "renewal_reminders"

/** Set on the Intent that opens [MainActivity] from the "I cancelled this" notification action. */
const val EXTRA_PENDING_DELETE_ID = "pending_delete_subscription_id"

/**
 * Set on the Intent that opens [MainActivity] from the grouped renewal notification's
 * "Review both"/"Review all" action (see [notifyGroupedRenewal]) - scrolls straight to the
 * Subscriptions ledger instead of landing at the top of the Dashboard.
 */
const val EXTRA_SCROLL_TO_SUBSCRIPTIONS = "scroll_to_subscriptions"

/**
 * Set on every Intent that opens [MainActivity] from a notification action, naming that
 * notification's own ID so MainActivity can dismiss it on the way in. `setAutoCancel(true)`
 * only dismisses a notification when its main body/content is tapped - Android does NOT auto-
 * dismiss on an `addAction()` button tap, even when the action reuses the same PendingIntent as
 * the content (see docs/DECISIONS.md) - so without this, tapping "I cancelled this" or "Review
 * both"/"Review all" left the notification sitting in the shade after the user had acted on it.
 */
const val EXTRA_NOTIFICATION_ID_TO_DISMISS = "notification_id_to_dismiss"

// The content-tap intent and the "I cancelled this" action both target MainActivity now (see
// docs/DECISIONS.md) - PendingIntent.getActivity() calls with the same request code and the
// same target component are treated as the same PendingIntent regardless of their extras
// (Intent.filterEquals ignores extras), so the two need distinct request codes or tapping one
// would silently update/replace the other.
private const val CANCEL_REQUEST_CODE_OFFSET = 10_000_000

// Derived from how many subscriptions are in the group, not a single fixed ID - guaranteed not
// to collide with any per-subscription ID (subscription.id * 10 + daysUntilRenewal, always
// positive), and lets a "review both" (2) and a "review all" (3+) coexist as distinct
// notifications rather than one overwriting the other via NotificationManager's notify(id, ...).
private fun groupedNotificationId(subscriptionCount: Int): Int = -1000 - subscriptionCount

fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Renewal reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminds you before a subscription renews"
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}

/**
 * Copy is tiered by how far out the reminder fires, not one fixed template - see
 * docs/DECISIONS.md ("Notification copy redesigned around real cancellation psychology" and
 * its two follow-up rounds). Locked-in design:
 *
 * Monthly (RenewalChecker.MONTHLY_REMINDER_DAYS = {3, 1}):
 *   T-3 (first): a self-confrontation question, the amount only appears in the body
 *   T-1 (last):  "Cancel X, save $Y/yr" - the validated, highest-intensity line
 *
 * Yearly (RenewalChecker.YEARLY_REMINDER_DAYS = {7, 3, 1}):
 *   T-7 (first):  names the default-effect trap directly ("do nothing, keep paying")
 *   T-3 (middle): a plain, blunt loss statement
 *   T-1 (last):   "Cancel X, save $Y" - same validated closing line as monthly
 *
 * The stage is derived here from (billingCycle, daysUntilRenewal) rather than passed in from
 * RenewalChecker, so all the actual wording stays in one file - at the cost of duplicating the
 * {3,1}/{7,3,1} day numbers; if those cascades ever change, this needs updating too.
 *
 * [allSubscriptions] is the full list (not just the ones due soon) so the large icon's color
 * matches the exact same index-based BadgeHues assignment the Dashboard uses.
 *
 * Amounts are converted to the device's home currency and formatted with [formatMoney] - the
 * exact same function the Dashboard's hero tile uses (see docs/DECISIONS.md, "Notification
 * currency matches the Dashboard") - rather than showing the subscription's original currency,
 * so a EUR subscription reads in the same ₹/$ the rest of the app already converts everything
 * into.
 */
fun notifyRenewal(
    context: Context,
    subscription: Subscription,
    daysUntilRenewal: Long,
    allSubscriptions: List<Subscription>
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED
    ) {
        return // permission not granted - nothing we can do from a background worker
    }

    ensureNotificationChannel(context)

    val homeCurrency = CurrencyConverter.homeCurrency()
    val amount = formatMoney(CurrencyConverter.convert(subscription.cost, subscription.currency, homeCurrency), homeCurrency)
    val annual = formatMoney(CurrencyConverter.convert(annualCost(subscription), subscription.currency, homeCurrency), homeCurrency)
    val isFirstReminder = when (subscription.billingCycle) {
        BillingCycle.MONTHLY -> daysUntilRenewal == 3L
        BillingCycle.YEARLY -> daysUntilRenewal == 7L
    }
    val isLastReminder = daysUntilRenewal == 1L

    val (title, body) = when {
        isLastReminder ->
            "Cancel ${subscription.name}, save $annual/yr" to "Charges tomorrow"

        subscription.billingCycle == BillingCycle.MONTHLY && isFirstReminder ->
            "Still paying for ${subscription.name}?" to "$daysUntilRenewal days · $annual/yr"

        subscription.billingCycle == BillingCycle.YEARLY && isFirstReminder ->
            "Do nothing, keep paying $amount" to "${subscription.name} renews in $daysUntilRenewal days"

        else -> // yearly middle reminder (T-3)
            "$amount is about to leave your account" to "${subscription.name} renews in $daysUntilRenewal days"
    }

    // A stable, unique-per-subscription-per-milestone ID avoids overwriting the other reminder
    val notificationId = (subscription.id * 10 + daysUntilRenewal).toInt()

    // Tapping the notification body opens the app (it did nothing before this - a real gap,
    // not just a missing nice-to-have: setAutoCancel alone only dismisses the notification).
    val openAppIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }
    val contentPendingIntent = PendingIntent.getActivity(
        context, notificationId, openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // "I cancelled this" opens the app straight into the same delete-confirmation dialog used
    // everywhere else in the app (see docs/DECISIONS.md) - it deliberately does NOT delete
    // directly. A single tap from a notification should never silently and irreversibly
    // remove data; it should land the user exactly where they'd end up tapping the row
    // themselves, one confirmation away from actually deleting it.
    val cancelIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        putExtra(EXTRA_PENDING_DELETE_ID, subscription.id)
        putExtra(EXTRA_NOTIFICATION_ID_TO_DISMISS, notificationId)
    }
    val cancelPendingIntent = PendingIntent.getActivity(
        context, notificationId + CANCEL_REQUEST_CODE_OFFSET, cancelIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Large icon reuses the subscription's own Dashboard badge color for visual continuity
    // (see docs/DECISIONS.md, notification design rounds); setColor tints the small icon with
    // the app's fixed brand blue, independent of which subscription this is.
    val badgeIndex = allSubscriptions.indexOfFirst { it.id == subscription.id }.coerceAtLeast(0)
    val badgeColor = BadgeHues[badgeIndex % BadgeHues.size].toArgb()
    val largeIcon = createInitialIcon(subscription.name.firstOrNull() ?: '?', badgeColor)

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(AccentBlue.toArgb())
        .setLargeIcon(largeIcon)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .addAction(0, "I cancelled this", cancelPendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(notificationId, notification)
}

/** A colored circle with the service's first letter, matching its Dashboard badge color. */
private fun createInitialIcon(letter: Char, colorArgb: Int): Bitmap {
    val size = 128
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorArgb })

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = size * 0.5f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    val textY = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(letter.uppercaseChar().toString(), size / 2f, textY, textPaint)
    return bitmap
}

/**
 * Bundles multiple same-run reminders into one notification instead of firing one per
 * subscription (see docs/DECISIONS.md) - the same fatigue reasoning that already caps each
 * subscription's own cascade at 3 pings, applied across subscriptions instead of across time.
 * The action opens the app scrolled straight to the Subscriptions ledger (via
 * [EXTRA_SCROLL_TO_SUBSCRIPTIONS]) rather than any per-subscription action, since a combined
 * notification has no single subscription to act on.
 */
fun notifyGroupedRenewal(context: Context, subscriptions: List<Subscription>, allSubscriptions: List<Subscription>) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }

    ensureNotificationChannel(context)

    val homeCurrency = CurrencyConverter.homeCurrency()
    val total = subscriptions.sumOf { CurrencyConverter.convert(it.cost, it.currency, homeCurrency) }
    val title = "Cancel & save ${formatMoney(total, homeCurrency)} this week"
    val body = subscriptions.joinToString(", ") {
        "${it.name} (${formatMoney(CurrencyConverter.convert(it.cost, it.currency, homeCurrency), homeCurrency)})"
    } + " renew soon"
    val actionLabel = if (subscriptions.size == 2) "Review both" else "Review all"
    val notificationId = groupedNotificationId(subscriptions.size)

    val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        putExtra(EXTRA_SCROLL_TO_SUBSCRIPTIONS, true)
        putExtra(EXTRA_NOTIFICATION_ID_TO_DISMISS, notificationId)
    }
    val pendingIntent = PendingIntent.getActivity(
        context, notificationId, openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(AccentBlue.toArgb())
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .addAction(0, actionLabel, pendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(notificationId, notification)
}

private fun annualCost(subscription: Subscription): Double = when (subscription.billingCycle) {
    BillingCycle.MONTHLY -> subscription.cost * 12
    BillingCycle.YEARLY -> subscription.cost
}
