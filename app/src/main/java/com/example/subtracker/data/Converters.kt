package com.example.subtracker.data

import androidx.room.TypeConverter
import com.example.subtracker.model.BillingCycle
import java.time.LocalDate

class Converters {
    // Stored as a plain ISO-8601 string ("2026-09-18") - human-readable directly in any
    // DB browser, and still sorts correctly as text since it's zero-padded (see docs/DECISIONS.md).
    @TypeConverter
    fun isoStringToLocalDate(iso: String?): LocalDate? = iso?.let { LocalDate.parse(it) }

    @TypeConverter
    fun localDateToIsoString(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun nameToBillingCycle(name: String?): BillingCycle? = name?.let { BillingCycle.valueOf(it) }

    @TypeConverter
    fun billingCycleToName(cycle: BillingCycle?): String? = cycle?.name
}
