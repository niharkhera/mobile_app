package com.example.subtracker.ui.confirm

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicTextField
import com.example.subtracker.model.BillingCycle
import com.example.subtracker.parser.ParsedSubscription
import com.example.subtracker.ui.theme.HeroGradientEnd
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

// Small, fixed list - matches the "keep scope small" standing rule. Add more here if needed.
private val COMMON_CURRENCIES = listOf("USD", "EUR", "GBP", "INR", "JPY", "AUD", "CAD")
private val DATE_FORMATTER = DateTimeFormatter.ofPattern("MMM d, yyyy")

/**
 * The "Editable Tiles" layout (see docs/DECISIONS.md) - deliberately the same shape as the
 * read-only Upload screen before it (hero name card, tile grid, standalone cycle row), so the
 * hand-off from "here's what we found" to "now fix anything wrong" feels like one continuous
 * screen instead of a jump to an unrelated form. Billing cycle is a standalone toggle, not a
 * fourth tile - a binary choice belongs in an always-visible control, not behind a tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmEditScreen(
    parsed: ParsedSubscription?,
    isSaving: Boolean,
    onSave: (name: String, cost: Double, currency: String, billingCycle: BillingCycle, renewalDate: LocalDate) -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf(parsed?.name ?: "") }
    var costText by remember { mutableStateOf(parsed?.cost?.toString() ?: "") }
    var currency by remember { mutableStateOf(parsed?.currency ?: "USD") }
    var billingCycle by remember { mutableStateOf(parsed?.billingCycle ?: BillingCycle.MONTHLY) }
    var renewalDate by remember { mutableStateOf(parsed?.renewalDate ?: LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Confirm Details", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "Tap anything to edit it",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )

        // Hero-style editable service name - same card treatment as the Upload screen's
        // "detected service" card, now an actual text field instead of read-only text.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, HeroGradientEnd)))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    "SERVICE NAME",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f),
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    textStyle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White),
                    cursorBrush = SolidColor(Color.White),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .testTag("service_name_field")
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.White.copy(alpha = 0.4f))
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EditableTextTile(
                label = "Cost",
                value = costText,
                onValueChange = { costText = it },
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f)
            )
            TappableTile(
                label = "Currency",
                value = currency,
                onClick = { showCurrencyPicker = true },
                modifier = Modifier.weight(1f)
            )
        }

        TappableTile(
            label = "Renewal date",
            value = renewalDate.format(DATE_FORMATTER),
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth()
        )

        Column {
            Text(
                "BILLING CYCLE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BillingCycle.entries.forEach { cycle ->
                    val selected = billingCycle == cycle
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { billingCycle = cycle }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            cycle.name.lowercase().replaceFirstChar { it.uppercase() },
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                val cost = costText.toDoubleOrNull() ?: 0.0
                onSave(name, cost, currency, billingCycle, renewalDate)
            },
            enabled = name.isNotBlank() && !isSaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Check, contentDescription = null)
            Text(" Save")
        }
    }

    if (showCurrencyPicker) {
        AlertDialog(
            onDismissRequest = { showCurrencyPicker = false },
            title = { Text("Select currency") },
            text = {
                Column {
                    COMMON_CURRENCIES.forEach { code ->
                        TextButton(
                            onClick = {
                                currency = code
                                showCurrencyPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(code, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCurrencyPicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showDatePicker) {
        // DatePickerState works in UTC internally - convert both directions via UTC to
        // avoid an off-by-one-day error that a local timezone conversion would introduce.
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = renewalDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        renewalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun EditableTextTile(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .border(1.5.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(14.dp)
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            ),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TappableTile(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .border(1.5.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
