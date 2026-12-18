package com.example.subtracker.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.subtracker.data.AppDatabase
import com.example.subtracker.data.Subscription
import com.example.subtracker.data.SubscriptionRepository
import com.example.subtracker.data.nextFutureRenewalDate
import com.example.subtracker.model.BillingCycle
import com.example.subtracker.ocr.OcrProcessor
import com.example.subtracker.parser.ParsedSubscription
import com.example.subtracker.parser.SubscriptionParser
import com.example.subtracker.widget.updateDeSubWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class SubscriptionViewModel(application: Application) : AndroidViewModel(application) {

    private val ocrProcessor = OcrProcessor()
    private val parser = SubscriptionParser()
    private val repository = SubscriptionRepository(
        AppDatabase.getInstance(application).subscriptionDao()
    )

    val subscriptions: StateFlow<List<Subscription>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    data class PendingSave(
        val name: String,
        val cost: Double,
        val currency: String,
        val billingCycle: BillingCycle,
        val renewalDate: LocalDate
    )

    data class UiState(
        val pickedImage: Bitmap? = null,
        val isProcessing: Boolean = false,
        val extractedText: String? = null,
        val parsed: ParsedSubscription? = null,
        val error: String? = null,
        val justSaved: Boolean = false,
        val pendingDuplicateConfirmation: PendingSave? = null,
        val isSaving: Boolean = false
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun onImageSelected(bitmap: Bitmap) {
        _uiState.value = UiState(pickedImage = bitmap, isProcessing = true)
        viewModelScope.launch {
            try {
                val text = ocrProcessor.extractText(bitmap)
                // Raw OCR text used to have its own on-screen debug panel - removed as UI
                // clutter (see docs/DECISIONS.md). Logcat is the right place for this: a
                // developer diagnosing a bad parse can still see exactly what OCR read,
                // without a real user ever seeing an internal debugging artifact.
                Log.d("OcrDebug", text)
                val parsed = parser.parse(text)
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    extractedText = text,
                    parsed = parsed
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    error = e.message ?: "Text extraction failed"
                )
            }
        }
    }

    /**
     * Checks for an exact match first; if found, asks for confirmation instead of guessing.
     *
     * Normalizes renewalDate to its next future occurrence *before* the duplicate check (not
     * just before insert) - otherwise re-scanning the same old screenshot a second time would
     * compute the same past date, fail to match the already-rolled-forward stored row, and
     * silently create a duplicate instead of finding the original (see Subscription.kt).
     */
    fun confirmAndSave(name: String, cost: Double, currency: String, billingCycle: BillingCycle, renewalDate: LocalDate) {
        val normalizedDate = nextFutureRenewalDate(renewalDate, billingCycle)
        _uiState.value = _uiState.value.copy(isSaving = true)
        viewModelScope.launch {
            val existing = repository.findExactMatch(name, cost, currency, billingCycle, normalizedDate)
            if (existing != null) {
                _uiState.value = _uiState.value.copy(
                    pendingDuplicateConfirmation = PendingSave(name, cost, currency, billingCycle, normalizedDate)
                )
            } else {
                performSave(name, cost, currency, billingCycle, normalizedDate)
            }
        }
    }

    fun confirmDuplicateSaveAnyway() {
        val pending = _uiState.value.pendingDuplicateConfirmation ?: return
        viewModelScope.launch {
            performSave(pending.name, pending.cost, pending.currency, pending.billingCycle, pending.renewalDate)
        }
    }

    fun cancelDuplicateSave() {
        _uiState.value = _uiState.value.copy(pendingDuplicateConfirmation = null, isSaving = false)
    }

    private suspend fun performSave(name: String, cost: Double, currency: String, billingCycle: BillingCycle, renewalDate: LocalDate) {
        repository.save(
            Subscription(name = name, cost = cost, currency = currency, billingCycle = billingCycle, renewalDate = renewalDate)
        )
        updateDeSubWidget(getApplication())
        _uiState.value = UiState(justSaved = true)
    }

    fun resetSavedFlag() {
        _uiState.value = _uiState.value.copy(justSaved = false)
    }

    fun deleteSubscription(subscription: Subscription) {
        viewModelScope.launch {
            repository.delete(subscription)
            updateDeSubWidget(getApplication())
        }
    }

    override fun onCleared() {
        parser.close()
        super.onCleared()
    }
}
