package com.example.subtracker.ui.upload

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subtracker.model.BillingCycle
import com.example.subtracker.ui.theme.HeroGradientEnd
import com.example.subtracker.ui.theme.SuccessGreenText
import com.example.subtracker.ui.theme.WarningAmber
import com.example.subtracker.viewmodel.SubscriptionViewModel
import java.time.format.DateTimeFormatter

@Composable
fun UploadScreen(
    modifier: Modifier = Modifier,
    viewModel: SubscriptionViewModel = viewModel(),
    onContinueToConfirm: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val bitmap = uriToBitmap(context, uri)
            viewModel.onImageSelected(bitmap)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Add Subscription",
                style = MaterialTheme.typography.titleLarge
            )
        }

        Button(
            onClick = { pickImageLauncher.launch("image/*") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text(" Pick Screenshot")
        }

        uiState.pickedImage?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Selected screenshot",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )
        }

        if (uiState.isProcessing) {
            CircularProgressIndicator()
            Text("Extracting text...")
        }

        uiState.error?.let { error ->
            Text(
                text = "Error: $error",
                color = MaterialTheme.colorScheme.error
            )
        }

        uiState.parsed?.let { parsed ->
            ParsedResultCard(parsed)

            Button(
                onClick = onContinueToConfirm,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue ")
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }

    }
}

/**
 * Read-only preview of what OCR + the parser found, shown right after a screenshot is
 * picked - the "Tiles" layout the user chose from 7 mockup options (see docs/DECISIONS.md).
 * Deliberately plain/tabular rather than the more "finished-looking" Wallet Pass option:
 * this screen's job is verification before the user commits anything, so each field gets
 * equal visual weight for fast scanning rather than a polished, "already final" feel that
 * could make people trust an OCR mistake without actually checking it.
 */
@Composable
internal fun ParsedResultCard(parsed: com.example.subtracker.parser.ParsedSubscription) {
    val allFound = parsed.name != null && parsed.cost != null &&
        parsed.billingCycle != null && parsed.renewalDate != null
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Text("🖼️", fontSize = 16.sp)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                "Screenshot read successfully",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(Icons.Filled.Check, contentDescription = null, tint = SuccessGreenText)
        }

        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, HeroGradientEnd)))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    "DETECTED SERVICE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f),
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    parsed.name ?: "Unknown",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ParsedTile("Cost", parsed.cost?.let { "%.2f".format(it) } ?: "?", Modifier.weight(1f))
            ParsedTile("Currency", parsed.currency ?: "?", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        ParsedTile("Renewal date", parsed.renewalDate?.format(dateFormatter) ?: "?", Modifier.fillMaxWidth())

        Spacer(Modifier.height(16.dp))

        // Billing cycle is its own row, not a third grid tile - matches the Confirm screen's
        // layout (see docs/DECISIONS.md), which pulled it out of the tile grid entirely since
        // a binary choice belongs in an always-visible toggle, not a tap-to-reveal tile. Kept
        // structurally identical here (just non-interactive) so the hand-off between this
        // read-only screen and the editable one next feels like the same shape, not a jump.
        Text(
            "BILLING CYCLE",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BillingCycle.entries.forEach { cycle ->
                val detected = parsed.billingCycle == cycle
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .background(if (detected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        cycle.name.lowercase().replaceFirstChar { it.uppercase() },
                        fontWeight = FontWeight.Bold,
                        color = if (detected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (allFound) SuccessGreenText else WarningAmber)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (allFound) {
                    "All fields recognized - review on the next screen before saving"
                } else {
                    "Some fields need your input - review on the next screen"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ParsedTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(14.dp)
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun uriToBitmap(context: Context, uri: Uri): Bitmap {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source)
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
}
