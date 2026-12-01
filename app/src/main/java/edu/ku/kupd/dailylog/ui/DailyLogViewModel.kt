package edu.ku.kupd.dailylog.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import edu.ku.kupd.dailylog.data.LogRepository
import edu.ku.kupd.dailylog.export.ExportShareHelper
import edu.ku.kupd.dailylog.model.CallEntry
import edu.ku.kupd.dailylog.model.ContrabandCheckState
import edu.ku.kupd.dailylog.model.DailyLogDocument
import edu.ku.kupd.dailylog.model.PersistedAppState
import edu.ku.kupd.dailylog.model.VehicleInspectionState
import edu.ku.kupd.dailylog.voice.VoiceCommand
import edu.ku.kupd.dailylog.voice.VoiceFieldId
import edu.ku.kupd.dailylog.voice.VoiceInputManager
import edu.ku.kupd.dailylog.voice.VoiceInputParser
import edu.ku.kupd.dailylog.voice.VoiceUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class LaunchSpeechIntent(val fieldId: VoiceFieldId, val intent: Intent) : UiEvent
    data class LaunchChooserIntent(val intent: Intent) : UiEvent
    data class FocusField(val fieldId: VoiceFieldId) : UiEvent
    data class OpenPdfPreview(val pdfFile: File) : UiEvent
}

class DailyLogViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LogRepository(application.filesDir)
    private val voiceManager = VoiceInputManager(application)

    private val _appState = MutableStateFlow(repository.load())
    val appState: StateFlow<PersistedAppState> = _appState.asStateFlow()

    val voiceState: StateFlow<VoiceUiState> = voiceManager.state

    private val _editingCall = MutableStateFlow<CallEntry?>(null)
    val editingCall: StateFlow<CallEntry?> = _editingCall.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        val initial = _appState.value
        val cur = initial.currentLog
        val profile = initial.officerProfile
        if (cur.officerName.isBlank() && profile.officerName.isNotBlank()) {
            val prefilled = cur.copy(
                officerName = profile.officerName,
                esn = cur.esn.ifBlank { profile.esn },
                district = cur.district.ifBlank { profile.defaultDistrict },
                shift = cur.shift.ifBlank { profile.defaultShift },
                officerSignature = cur.officerSignature.ifBlank { profile.officerSignature }.ifBlank { profile.officerName },
                officerSignatureEsn = cur.officerSignatureEsn.ifBlank { profile.esn }
            )
            _appState.value = repository.updateCurrentLog(initial, prefilled)
        }
    }

    fun updateLog(transform: (DailyLogDocument) -> DailyLogDocument) {
        val current = _appState.value
        _appState.value = repository.updateCurrentLog(current, transform(current.currentLog))
    }

    fun updateInspection(transform: (VehicleInspectionState) -> VehicleInspectionState) {
        updateLog { it.copy(inspection = transform(it.inspection)) }
    }

    fun updateContraband(transform: (ContrabandCheckState) -> ContrabandCheckState) {
        updateLog { it.copy(contraband = transform(it.contraband)) }
    }

    fun selectVehicle(vehicleNumber: String) {
        _appState.value = repository.selectVehicle(_appState.value, vehicleNumber)
    }

    fun setDefaultRecipientEmail(email: String) {
        _appState.value = repository.updateOfficerPreferences(_appState.value) {
            it.copy(defaultRecipientEmail = email)
        }
    }

    fun toggleDarkMode() {
        _appState.value = repository.updateOfficerPreferences(_appState.value) {
            val next = when (it.darkModePreference) {
                null -> true
                true -> false
                false -> null
            }
            it.copy(darkModePreference = next)
        }
    }

    fun adjustManualCount(key: String, delta: Int) {
        updateLog { log ->
            val currentMap = log.manualCountOverrides.toMutableMap()
            currentMap[key] = (currentMap[key] ?: 0) + delta
            log.copy(manualCountOverrides = currentMap)
        }
    }

    fun startNewShift() {
        _appState.value = repository.startNewShift(_appState.value)
        _events.tryEmit(UiEvent.ShowMessage("New shift started. Calls cleared; previous shift saved in Past Shifts."))
    }

    fun loadArchivedShift(id: String) {
        _appState.value = repository.loadArchivedShiftIntoCurrent(_appState.value, id)
        _events.tryEmit(UiEvent.ShowMessage("Loaded archived shift."))
    }

    // Call Editor Management
    fun openNewCall(autoStartVoice: Boolean = false) {
        val draft = CallEntry(
            id = UUID.randomUUID().toString(),
            timeIn = DailyLogDocument.nowMilitary(),
            callType = ""
        )
        _editingCall.value = draft
        if (autoStartVoice) {
            val firstBlank = nextBlankCallField(null, draft) ?: VoiceFieldId.CALL_CALLED_OUT_AS
            startVoiceForField(firstBlank)
        }
    }

    fun openEditCall(call: CallEntry) {
        _editingCall.value = call
    }

    fun updateEditingCall(transform: (CallEntry) -> CallEntry) {
        _editingCall.value = _editingCall.value?.let(transform)
    }

    fun dismissCallEditor() {
        voiceManager.stopListening()
        _editingCall.value = null
    }

    fun saveEditingCall() {
        val call = _editingCall.value ?: return
        updateLog { log ->
            val exists = log.calls.any { it.id == call.id }
            val updatedCalls = if (exists) {
                log.calls.map { if (it.id == call.id) call else it }
            } else {
                log.calls + call
            }
            log.copy(calls = updatedCalls)
        }
        voiceManager.stopListening()
        _editingCall.value = null
    }

    fun deleteCall(callId: String) {
        updateLog { log -> log.copy(calls = log.calls.filterNot { it.id == callId }) }
    }

    fun clearCallNow(callId: String) {
        val now = DailyLogDocument.nowMilitary()
        updateLog { log ->
            log.copy(calls = log.calls.map { if (it.id == callId) it.copy(timeOut = now) else it })
        }
    }

    // Voice Entry & Auto-Skip to Next Blank Field
    fun setVoiceAutoAdvance(enabled: Boolean) {
        voiceManager.setAutoAdvance(enabled)
    }

    fun stopVoice() {
        voiceManager.stopListening()
    }

    fun startVoiceFillBlankShiftFields() {
        val firstBlank = VoiceInputParser.findNextBlankField<VoiceFieldId>(
            current = null,
            orderedFields = VoiceFieldId.SHIFT_FIELDS,
            isBlank = ::isFieldBlank
        )
        if (firstBlank == null) {
            _events.tryEmit(UiEvent.ShowMessage("All Shift & Vehicle fields are already filled."))
            return
        }
        startVoiceForField(firstBlank)
    }

    fun startVoiceForField(fieldId: VoiceFieldId, customLabel: String? = null) {
        val label = customLabel ?: labelForField(fieldId)
        _events.tryEmit(UiEvent.FocusField(fieldId))
        voiceManager.startListening(
            fieldId = fieldId,
            promptLabel = label,
            onResult = { id, spoken -> handleVoiceResult(id, spoken) },
            onFallbackIntent = { id, intent ->
                _events.tryEmit(UiEvent.LaunchSpeechIntent(id, intent))
            }
        )
    }

    fun handleFallbackSpeechResult(fieldId: VoiceFieldId, spoken: String) {
        handleVoiceResult(fieldId, spoken)
    }

    fun skipCurrentVoiceField() {
        val active = voiceState.value.activeField ?: return
        voiceManager.stopListening()
        advanceToNextBlankAfter(active)
    }

    fun focusNextBlankAfter(fieldId: VoiceFieldId) {
        val next = findNextBlankAfter(fieldId)
        if (next != null) {
            _events.tryEmit(UiEvent.FocusField(next))
        }
    }

    private fun handleVoiceResult(fieldId: VoiceFieldId, spoken: String) {
        when (val cmd = VoiceInputParser.parseCommand(spoken)) {
            VoiceCommand.Stop -> {
                voiceManager.stopListening()
                return
            }
            VoiceCommand.Skip -> {
                advanceToNextBlankAfter(fieldId)
                return
            }
            is VoiceCommand.Text -> {
                applySpokenValue(fieldId, cmd.value)
                if (voiceState.value.autoAdvanceEnabled) {
                    advanceToNextBlankAfter(fieldId)
                }
            }
        }
    }

    private fun advanceToNextBlankAfter(fieldId: VoiceFieldId) {
        val next = findNextBlankAfter(fieldId)
        if (next != null) {
            viewModelScope.launch {
                _events.tryEmit(UiEvent.FocusField(next))
                delay(420)
                startVoiceForField(next)
            }
        } else {
            _events.tryEmit(UiEvent.ShowMessage("All blank fields completed."))
        }
    }

    private fun findNextBlankAfter(fieldId: VoiceFieldId): VoiceFieldId? {
        return when (fieldId) {
            in VoiceFieldId.SHIFT_FIELDS -> VoiceInputParser.findNextBlankField(
                current = fieldId,
                orderedFields = VoiceFieldId.SHIFT_FIELDS,
                isBlank = ::isFieldBlank
            )
            in VoiceFieldId.CALL_FIELDS -> nextBlankCallField(fieldId, _editingCall.value)
            else -> null
        }
    }

    private fun nextBlankCallField(after: VoiceFieldId?, call: CallEntry?): VoiceFieldId? {
        if (call == null) return null
        return VoiceInputParser.findNextBlankField(
            current = after,
            orderedFields = VoiceFieldId.CALL_FIELDS
        ) { f ->
            when (f) {
                VoiceFieldId.CALL_TIME_IN -> call.timeIn.isBlank()
                VoiceFieldId.CALL_TIME_OUT -> call.timeOut.isBlank()
                VoiceFieldId.CALL_CALLED_OUT_AS -> call.callType.isBlank()
                VoiceFieldId.CALL_LOCATION -> call.location.isBlank()
                VoiceFieldId.CALL_PERSON -> call.person.isBlank()
                VoiceFieldId.CALL_DESCRIPTION -> call.description.isBlank()
                VoiceFieldId.CALL_DISPOSITION -> call.dispositionCode.isBlank()
                VoiceFieldId.CALL_HOW_HANDLED -> call.howHandled.isBlank()
                else -> false
            }
        }
    }

    private fun isFieldBlank(fieldId: VoiceFieldId): Boolean {
        val log = _appState.value.currentLog
        val call = _editingCall.value
        return when (fieldId) {
            VoiceFieldId.DATE -> log.date.isBlank()
            VoiceFieldId.VEHICLE_NUMBER -> log.vehicleNumber.isBlank()
            VoiceFieldId.DISTRICT -> log.district.isBlank()
            VoiceFieldId.SHIFT -> log.shift.isBlank()
            VoiceFieldId.OFFICER_NAME -> log.officerName.isBlank()
            VoiceFieldId.ESN -> log.esn.isBlank()
            VoiceFieldId.BEGINNING_MILEAGE -> log.beginningMileage.isBlank()
            VoiceFieldId.ENDING_MILEAGE -> log.endingMileage.isBlank()
            VoiceFieldId.DESCRIBE_NEW_DAMAGE -> log.inspection.describeNewDamage.isBlank()
            VoiceFieldId.CALL_TIME_IN -> call?.timeIn.isNullOrBlank()
            VoiceFieldId.CALL_TIME_OUT -> call?.timeOut.isNullOrBlank()
            VoiceFieldId.CALL_CALLED_OUT_AS -> call?.callType.isNullOrBlank()
            VoiceFieldId.CALL_LOCATION -> call?.location.isNullOrBlank()
            VoiceFieldId.CALL_PERSON -> call?.person.isNullOrBlank()
            VoiceFieldId.CALL_DESCRIPTION -> call?.description.isNullOrBlank()
            VoiceFieldId.CALL_DISPOSITION -> call?.dispositionCode.isNullOrBlank()
            VoiceFieldId.CALL_HOW_HANDLED -> call?.howHandled.isNullOrBlank()
        }
    }

    private fun applySpokenValue(fieldId: VoiceFieldId, text: String) {
        when (fieldId) {
            VoiceFieldId.DATE -> updateLog { it.copy(date = text) }
            VoiceFieldId.VEHICLE_NUMBER -> selectVehicle(VoiceInputParser.parseMileageOrNumber(text))
            VoiceFieldId.DISTRICT -> updateLog { it.copy(district = text) }
            VoiceFieldId.SHIFT -> updateLog { it.copy(shift = text) }
            VoiceFieldId.OFFICER_NAME -> updateLog {
                it.copy(
                    officerName = text,
                    officerSignature = it.officerSignature.ifBlank { text }
                )
            }
            VoiceFieldId.ESN -> updateLog {
                val clean = VoiceInputParser.parseMileageOrNumber(text)
                it.copy(
                    esn = clean,
                    officerSignatureEsn = it.officerSignatureEsn.ifBlank { clean }
                )
            }
            VoiceFieldId.BEGINNING_MILEAGE -> updateLog {
                it.copy(beginningMileage = VoiceInputParser.parseMileageOrNumber(text))
            }
            VoiceFieldId.ENDING_MILEAGE -> updateLog {
                it.copy(endingMileage = VoiceInputParser.parseMileageOrNumber(text))
            }
            VoiceFieldId.DESCRIBE_NEW_DAMAGE -> updateInspection {
                it.copy(describeNewDamage = text)
            }
            VoiceFieldId.CALL_TIME_IN -> updateEditingCall {
                it.copy(timeIn = VoiceInputParser.parseMilitaryTime(text))
            }
            VoiceFieldId.CALL_TIME_OUT -> updateEditingCall {
                it.copy(timeOut = VoiceInputParser.parseMilitaryTime(text))
            }
            VoiceFieldId.CALL_CALLED_OUT_AS -> updateEditingCall {
                val (type, nature) = VoiceInputParser.parseCallTypeAndNature(text)
                it.copy(
                    callType = type ?: it.callType.ifBlank { "CFS" },
                    calledOutAs = if (nature.isNotBlank()) nature else it.calledOutAs
                )
            }
            VoiceFieldId.CALL_LOCATION -> updateEditingCall { it.copy(location = text) }
            VoiceFieldId.CALL_PERSON -> updateEditingCall { it.copy(person = text) }
            VoiceFieldId.CALL_DESCRIPTION -> updateEditingCall { it.copy(description = text) }
            VoiceFieldId.CALL_DISPOSITION -> updateEditingCall {
                val (disp, handled) = VoiceInputParser.parseDispositionAndHandling(text)
                it.copy(
                    dispositionCode = disp ?: text.trim().uppercase().take(6),
                    howHandled = if (handled.isNotBlank() && disp != null) handled else it.howHandled
                )
            }
            VoiceFieldId.CALL_HOW_HANDLED -> updateEditingCall {
                val (disp, handled) = VoiceInputParser.parseDispositionAndHandling(text)
                it.copy(
                    dispositionCode = disp ?: it.dispositionCode,
                    howHandled = handled.ifBlank { disp ?: text }
                )
            }
        }
    }

    // Export Actions
    fun emailBoth() {
        val ctx = getApplication<Application>()
        runCatching {
            val chooser = ExportShareHelper.buildEmailBothIntent(
                ctx,
                _appState.value.currentLog,
                _appState.value.officerProfile.defaultRecipientEmail
            )
            _events.tryEmit(UiEvent.LaunchChooserIntent(chooser))
        }.onFailure {
            _events.tryEmit(UiEvent.ShowMessage("Unable to open email app: ${it.message}"))
        }
    }

    fun uploadBoth() {
        val ctx = getApplication<Application>()
        runCatching {
            val chooser = ExportShareHelper.buildUploadBothIntent(ctx, _appState.value.currentLog)
            _events.tryEmit(UiEvent.LaunchChooserIntent(chooser))
        }.onFailure {
            _events.tryEmit(UiEvent.ShowMessage("Unable to open share sheet: ${it.message}"))
        }
    }

    fun saveBothToDownloads() {
        val ctx = getApplication<Application>()
        runCatching {
            val (docxName, pdfName) = ExportShareHelper.saveBothToDownloads(ctx, _appState.value.currentLog)
            _events.tryEmit(UiEvent.ShowMessage("Saved to Downloads/KUPD_Logs:\n$docxName & $pdfName"))
        }.onFailure {
            _events.tryEmit(UiEvent.ShowMessage("Save failed: ${it.message}"))
        }
    }

    fun previewPdf() {
        val ctx = getApplication<Application>()
        runCatching {
            val pair = ExportShareHelper.generateBothToCache(ctx, _appState.value.currentLog)
            _events.tryEmit(UiEvent.OpenPdfPreview(pair.pdfFile))
        }.onFailure {
            _events.tryEmit(UiEvent.ShowMessage("Preview failed: ${it.message}"))
        }
    }

    companion object {
        fun labelForField(fieldId: VoiceFieldId): String = when (fieldId) {
            VoiceFieldId.DATE -> "Date"
            VoiceFieldId.VEHICLE_NUMBER -> "Vehicle #"
            VoiceFieldId.DISTRICT -> "District #"
            VoiceFieldId.SHIFT -> "Shift"
            VoiceFieldId.OFFICER_NAME -> "Officer Name"
            VoiceFieldId.ESN -> "ESN"
            VoiceFieldId.BEGINNING_MILEAGE -> "Beginning Mileage"
            VoiceFieldId.ENDING_MILEAGE -> "Ending Mileage"
            VoiceFieldId.DESCRIBE_NEW_DAMAGE -> "Describe New Damage"
            VoiceFieldId.CALL_TIME_IN -> "Time In (24h or say 'Now')"
            VoiceFieldId.CALL_TIME_OUT -> "Time Out (24h or say 'Skip')"
            VoiceFieldId.CALL_CALLED_OUT_AS -> "Called Out As (Type)"
            VoiceFieldId.CALL_LOCATION -> "Location"
            VoiceFieldId.CALL_PERSON -> "Person Involved"
            VoiceFieldId.CALL_DESCRIPTION -> "Description"
            VoiceFieldId.CALL_DISPOSITION -> "Disposition Code"
            VoiceFieldId.CALL_HOW_HANDLED -> "How Handled"
        }
    }
}
