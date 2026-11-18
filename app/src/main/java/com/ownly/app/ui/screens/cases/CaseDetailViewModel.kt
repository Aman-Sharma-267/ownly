package com.ownly.app.ui.screens.cases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ownly.app.OwnlyApplication
import com.ownly.app.data.ai.CaseSummaryGenerator
import com.ownly.app.data.ai.CaseSummaryResult
import com.ownly.app.data.ai.SellerMessageDraft
import com.ownly.app.data.ai.SellerMessageParser
import com.ownly.app.data.ai.SellerMessageResult
import com.ownly.app.data.model.Case
import com.ownly.app.data.model.TimelineEvent
import com.ownly.app.data.repo.CaseRepository
import com.ownly.app.reminders.ReminderScheduler
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CaseDetailUiState(
    val loading: Boolean = true,
    val case: Case? = null,
    val error: String? = null,
    val saving: Boolean = false,
    val actionError: String? = null,
    // Paste seller message → AI draft
    val sellerBusy: Boolean = false,
    val sellerDraft: SellerMessageDraft? = null,
    val sellerError: String? = null,
    // Draft summary
    val summaryBusy: Boolean = false,
    val summary: String? = null,
    val summaryError: String? = null,
    val deleted: Boolean = false,
)

class CaseDetailViewModel(
    private val app: OwnlyApplication,
    private val caseId: String,
) : ViewModel() {

    private val repo: CaseRepository = app.caseRepository
    private val sellerParser: SellerMessageParser = app.sellerMessageParser
    private val summaryGenerator: CaseSummaryGenerator = app.caseSummaryGenerator

    private val _uiState = MutableStateFlow(CaseDetailUiState())
    val uiState: StateFlow<CaseDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repo.observeCase(caseId).collect { case ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            case = case,
                            error = if (case == null) "This case no longer exists." else null,
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(loading = false, error = e.message ?: "Could not load this case.")
                }
            }
        }
    }

    // ---- Timeline ----

    fun addEvent(
        type: String,
        notes: String,
        eventDate: Long,
        followUpDate: Long?,
        referenceNumber: String = "",
    ) = runAction {
        val current = _uiState.value.case ?: return@runAction
        val now = System.currentTimeMillis()
        val event = TimelineEvent(
            id = UUID.randomUUID().toString(),
            type = type,
            notes = notes.trim(),
            eventDate = eventDate,
            referenceNumber = referenceNumber.trim(),
            followUpDate = followUpDate,
            createdAt = now,
        )
        repo.addEvent(current.id, event)
        if (followUpDate != null) {
            ReminderScheduler.scheduleFollowUp(
                context = app,
                caseId = current.id,
                caseTitle = current.title,
                productName = current.productName,
                dateMillis = followUpDate,
            )
        }
    }

    fun deleteEvent(eventId: String) = runAction {
        val current = _uiState.value.case ?: return@runAction
        repo.deleteEvent(current.id, eventId)
        val now = System.currentTimeMillis()
        val stillHasFollowUp = current.events
            .filterNot { it.id == eventId }
            .any { (it.followUpDate ?: 0L) >= now }
        if (!stillHasFollowUp) ReminderScheduler.cancelFollowUp(app, current.id)
    }

    fun setResolved(resolved: Boolean) = runAction {
        val current = _uiState.value.case ?: return@runAction
        if (current.resolved == resolved) return@runAction
        repo.setResolved(current.id, resolved)
        if (resolved) {
            ReminderScheduler.cancelFollowUp(app, current.id)
        } else {
            current.nextFollowUp
                ?.takeIf { it >= System.currentTimeMillis() }
                ?.let { date ->
                    ReminderScheduler.scheduleFollowUp(
                        context = app,
                        caseId = current.id,
                        caseTitle = current.title,
                        productName = current.productName,
                        dateMillis = date,
                    )
                }
        }
    }

    fun deleteCase() {
        val current = _uiState.value.case ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true, actionError = null) }
            try {
                ReminderScheduler.cancelFollowUp(app, current.id)
                repo.deleteCase(current.id)
                _uiState.update { it.copy(saving = false, deleted = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(saving = false, actionError = e.message ?: "Could not delete the case.")
                }
            }
        }
    }

    // ---- Paste seller message ----

    fun extractSellerMessage(message: String) {
        val current = _uiState.value.case ?: return
        if (message.isBlank()) return
        _uiState.update { it.copy(sellerBusy = true, sellerError = null) }
        viewModelScope.launch {
            when (val result = sellerParser.parse(message, current.productName, current.title)) {
                is SellerMessageResult.Success ->
                    _uiState.update {
                        it.copy(
                            sellerBusy = false,
                            sellerDraft = result.draft,
                        )
                    }
                is SellerMessageResult.Failure ->
                    _uiState.update { it.copy(sellerBusy = false, sellerError = result.message) }
            }
        }
    }

    /** Saves the AI draft only after the user has reviewed and confirmed it. */
    fun confirmSellerDraft(
        type: String,
        notes: String,
        eventDate: Long,
        followUpDate: Long?,
        referenceNumber: String,
    ) {
        _uiState.update { it.copy(sellerDraft = null) }
        addEvent(type, notes, eventDate, followUpDate, referenceNumber)
    }

    fun dismissSellerDraft() = _uiState.update { it.copy(sellerDraft = null) }

    fun dismissSellerError() = _uiState.update { it.copy(sellerError = null) }

    // ---- Draft summary ----

    fun draftSummary() {
        val current = _uiState.value.case ?: return
        _uiState.update { it.copy(summaryBusy = true, summaryError = null) }
        viewModelScope.launch {
            when (val result = summaryGenerator.generate(current)) {
                is CaseSummaryResult.Success ->
                    _uiState.update { it.copy(summaryBusy = false, summary = result.text) }
                is CaseSummaryResult.Failure ->
                    _uiState.update { it.copy(summaryBusy = false, summaryError = result.message) }
            }
        }
    }

    fun dismissSummary() = _uiState.update { it.copy(summary = null) }

    fun dismissSummaryError() = _uiState.update { it.copy(summaryError = null) }

    fun dismissActionError() = _uiState.update { it.copy(actionError = null) }

    // ---- Helper ----

    private fun runAction(block: suspend () -> Unit) {
        if (_uiState.value.saving) return
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true, actionError = null) }
            try {
                block()
                _uiState.update { it.copy(saving = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(saving = false, actionError = e.message ?: "Something went wrong.")
                }
            }
        }
    }

    companion object {
        fun factory(app: OwnlyApplication, caseId: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { CaseDetailViewModel(app, caseId) }
            }
    }
}
