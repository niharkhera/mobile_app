package com.example.subtracker

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.subtracker.ui.confirm.ConfirmEditScreen
import com.example.subtracker.ui.dashboard.DashboardScreen
import com.example.subtracker.ui.theme.SubTrackerTheme
import com.example.subtracker.ui.upload.UploadScreen
import com.example.subtracker.viewmodel.SubscriptionViewModel
import androidx.core.app.NotificationManagerCompat
import com.example.subtracker.work.EXTRA_NOTIFICATION_ID_TO_DISMISS
import com.example.subtracker.work.EXTRA_PENDING_DELETE_ID
import com.example.subtracker.work.EXTRA_SCROLL_TO_SUBSCRIPTIONS
import com.example.subtracker.work.schedulePeriodicRenewalCheck

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* if denied, notifications just won't show - handled gracefully in NotificationHelper */ }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        schedulePeriodicRenewalCheck(applicationContext)

        // Set when the notification's "I cancelled this" action opened this activity - see
        // docs/DECISIONS.md. Read once here rather than via onNewIntent since the notification's
        // PendingIntent uses FLAG_ACTIVITY_CLEAR_TASK, guaranteeing a fresh onCreate every time.
        val pendingDeleteId = intent.getLongExtra(EXTRA_PENDING_DELETE_ID, -1L).takeIf { it != -1L }
        val scrollToSubscriptions = intent.getBooleanExtra(EXTRA_SCROLL_TO_SUBSCRIPTIONS, false)

        // setAutoCancel(true) only dismisses a notification when its body is tapped, not when
        // an addAction() button is (see docs/DECISIONS.md) - so an action that opened this
        // activity has to explicitly dismiss its own notification here.
        intent.getIntExtra(EXTRA_NOTIFICATION_ID_TO_DISMISS, Int.MIN_VALUE)
            .takeIf { it != Int.MIN_VALUE }
            ?.let { NotificationManagerCompat.from(this).cancel(it) }

        setContent {
            SubTrackerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val windowSizeClass = calculateWindowSizeClass(this@MainActivity)
                    val navController = rememberNavController()
                    val viewModel: SubscriptionViewModel = viewModel()
                    val uiState by viewModel.uiState.collectAsState()
                    val subscriptions by viewModel.subscriptions.collectAsState()
                    val context = LocalContext.current

                    LaunchedEffect(uiState.justSaved) {
                        if (uiState.justSaved) {
                            Toast.makeText(context, "Saved!", Toast.LENGTH_SHORT).show()
                            viewModel.resetSavedFlag()
                            navController.popBackStack("dashboard", inclusive = false)
                        }
                    }

                    uiState.pendingDuplicateConfirmation?.let { pending ->
                        AlertDialog(
                            onDismissRequest = { viewModel.cancelDuplicateSave() },
                            title = { Text("Identical subscription already exists") },
                            text = {
                                Text(
                                    "${pending.name}, ${pending.cost} ${pending.currency}, ${pending.billingCycle}, " +
                                        "renews ${pending.renewalDate} is already saved. " +
                                        "Save this as a separate subscription anyway?"
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = { viewModel.confirmDuplicateSaveAnyway() }) {
                                    Text("Save anyway")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { viewModel.cancelDuplicateSave() }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = Modifier.padding(innerPadding),
                        enterTransition = { fadeIn(animationSpec = tween(200)) },
                        exitTransition = { fadeOut(animationSpec = tween(200)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(200)) },
                        popExitTransition = { fadeOut(animationSpec = tween(200)) }
                    ) {
                        composable("dashboard") {
                            DashboardScreen(
                                subscriptions = subscriptions,
                                onDelete = { viewModel.deleteSubscription(it) },
                                onAddSubscription = { navController.navigate("upload") },
                                widthSizeClass = windowSizeClass.widthSizeClass,
                                initialPendingDeleteId = pendingDeleteId,
                                scrollToSubscriptions = scrollToSubscriptions
                            )
                        }
                        composable("upload") {
                            UploadScreen(
                                viewModel = viewModel,
                                onContinueToConfirm = { navController.navigate("confirm") },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("confirm") {
                            ConfirmEditScreen(
                                parsed = uiState.parsed,
                                isSaving = uiState.isSaving,
                                onSave = { name, cost, currency, cycle, date ->
                                    viewModel.confirmAndSave(name, cost, currency, cycle, date)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
