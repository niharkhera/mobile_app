package com.example.subtracker.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

private const val UNIQUE_WORK_NAME = "renewal_check_daily"

// Big-tech notification services (calendar reminders, banking apps) avoid firing overnight -
// a reminder that arrives at 3am either wakes someone up (annoying, risks the user disabling
// notifications for the whole app) or is dismissed unread while asleep. WorkManager can't
// guarantee an exact time (Doze/battery optimization can delay it), but targeting a
// reasonable hour for the first run keeps subsequent daily runs landing near it too - a
// simple, honest best-effort rather than a heavier exact-alarm mechanism this app doesn't need.
private const val TARGET_HOUR = 10

/**
 * Call once (e.g. app start). UPDATE replaces any previously-scheduled request with this one
 * (e.g. picking up a new initial delay), unlike KEEP which would silently leave an old
 * schedule in place on every subsequent app start.
 */
fun schedulePeriodicRenewalCheck(context: Context) {
    val request = PeriodicWorkRequestBuilder<RenewalCheckWorker>(1, TimeUnit.DAYS)
        .setInitialDelay(delayUntilNextTargetHour(), TimeUnit.MILLISECONDS)
        .build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        UNIQUE_WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request
    )
}

private fun delayUntilNextTargetHour(): Long {
    val now = LocalDateTime.now()
    var target = now.withHour(TARGET_HOUR).withMinute(0).withSecond(0).withNano(0)
    if (!target.isAfter(now)) {
        target = target.plusDays(1)
    }
    return Duration.between(now, target).toMillis()
}
