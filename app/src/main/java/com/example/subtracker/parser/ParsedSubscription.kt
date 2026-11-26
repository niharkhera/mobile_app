package com.example.subtracker.parser

import com.example.subtracker.model.BillingCycle
import java.time.LocalDate

data class ParsedSubscription(
    val name: String? = null,
    val cost: Double? = null,
    val currency: String? = null,
    val billingCycle: BillingCycle? = null,
    val renewalDate: LocalDate? = null
)
