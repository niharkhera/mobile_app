package com.example.subtracker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.subtracker.model.BillingCycle
import java.time.Instant
import java.time.LocalDate

// No DB-level uniqueness constraint (see docs/DECISIONS.md, "Duplicate handling v2") - an
// identical row can be a real accidental duplicate OR a genuinely separate subscription
// (e.g. two family members' identical plans), and the data alone can't tell those apart.
// That decision now lives in application code (SubscriptionRepository.findExactMatch +
// a user confirmation dialog), not a silent DB constraint.
@Entity(tableName = "subscriptions")
data class Subscription(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    // NOCASE so "Netflix"/"netflix"/"NETFLIX" count as the same value when checking for a
    // match, while still storing/displaying whatever casing was actually typed.
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val cost: Double,
    val currency: String = "USD",
    val billingCycle: BillingCycle,
    val renewalDate: LocalDate,
    val sourceImagePath: String? = null,
    val createdAt: String = Instant.now().toString()
)
