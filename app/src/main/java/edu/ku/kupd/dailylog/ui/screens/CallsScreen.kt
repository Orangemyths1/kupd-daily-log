package edu.ku.kupd.dailylog.ui.screens

import edu.ku.kupd.dailylog.ui.theme.kupdCardBorder
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import edu.ku.kupd.dailylog.model.ActivitySummaryCounts
import edu.ku.kupd.dailylog.model.CallEntry
import edu.ku.kupd.dailylog.model.CallTypeOption
import edu.ku.kupd.dailylog.model.DailyLogDocument
import edu.ku.kupd.dailylog.model.DispositionOption
import edu.ku.kupd.dailylog.ui.components.StartNewShiftDialog
import edu.ku.kupd.dailylog.ui.components.TactileButtonStyle
import edu.ku.kupd.dailylog.ui.components.TactileChipButton
import edu.ku.kupd.dailylog.ui.components.TactileHaptic
import edu.ku.kupd.dailylog.ui.components.TactileIconButton
import edu.ku.kupd.dailylog.ui.components.TactilePrimaryButton
import edu.ku.kupd.dailylog.ui.components.VoiceListeningBanner
import edu.ku.kupd.dailylog.ui.components.premiumTactilePress
import edu.ku.kupd.dailylog.ui.components.VoiceOutlinedField
import edu.ku.kupd.dailylog.voice.VoiceFieldId
import edu.ku.kupd.dailylog.voice.VoiceUiState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CallsScreen(
    log: DailyLogDocument,
    savedLocations: List<String>,
    editingCall: CallEntry?,
    voiceState: VoiceUiState,
    focusRequesters: Map<VoiceFieldId, FocusRequester>,
    bringIntoViewRequesters: Map<VoiceFieldId, BringIntoViewRequester>,
    onAddCall: (autoVoice: Boolean) -> Unit,
    onEditCall: (CallEntry) -> Unit,
    onDeleteCall: (String) -> Unit,
    onClearCallNow: (String) -> Unit,
    onAdjustCount: (String, Int) -> Unit,
    onUpdateEditingCall: ((CallEntry) -> CallEntry) -> Unit,
    onSaveEditingCall: () -> Unit,
    onDismissEditingCall: () -> Unit,
    onMicClick: (VoiceFieldId, String) -> Unit,
    onNextBlank: (VoiceFieldId) -> Unit,
    onToggleAutoAdvance: (Boolean) -> Unit,
    onSkipVoiceField: () -> Unit,
    onStopVoice: () -> Unit,
    onStartNewShift: () -> Unit
) {
    var showCounts by remember { mutableStateOf(false) }
    var showNewShiftDialog by remember { mutableStateOf(false) }
    val counts = log.computedCounts()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "add_call_actions_top") {
            Spacer(Modifier.height(8.dp))
            AddCallActionRow(onAddCall = onAddCall)
        }

        item {
            Card(
                border = kupdCardBorder(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Shift Totals (${log.calls.size} logged)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TactilePrimaryButton(
                            onClick = { showCounts = !showCounts },
                            style = TactileButtonStyle.Text,
                            haptic = TactileHaptic.Tick
                        ) {
                            Text(if (showCounts) "Hide" else "Adjust Totals")
                            Icon(
                                if (showCounts) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }
                    }
                    Text(
                        text = "CFS: ${counts.cfs}  •  RPT: ${counts.rpt}  •  TS/Ped: ${counts.tsPed}  •  AC: ${counts.ac}  •  CTW: ${counts.ctw}  •  AR: ${counts.ar}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (showCounts) {
                        Spacer(Modifier.height(8.dp))
                        val items = listOf(
                            Triple("Calls for Service (CFS)", ActivitySummaryCounts.KEY_CFS, counts.cfs),
                            Triple("Reports Taken (RPT)", ActivitySummaryCounts.KEY_RPT, counts.rpt),
                            Triple("Traffic Stop / Ped (TS/Ped)", ActivitySummaryCounts.KEY_TS_PED, counts.tsPed),
                            Triple("Behavioral Response (BRT)", ActivitySummaryCounts.KEY_BRT, counts.brt),
                            Triple("Admin Activity (AA)", ActivitySummaryCounts.KEY_AA, counts.aa),
                            Triple("Arrest (AR)", ActivitySummaryCounts.KEY_AR, counts.ar),
                            Triple("Criminal Trespass (CTW)", ActivitySummaryCounts.KEY_CTW, counts.ctw),
                            Triple("Elopement (E)", ActivitySummaryCounts.KEY_ELOPEMENT, counts.elopement),
                            Triple("Area Check (AC)", ActivitySummaryCounts.KEY_AC, counts.ac)
                        )
                        items.forEach { (label, key, value) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TactileChipButton(text = "−", onClick = { onAdjustCount(key, -1) })
                                    Text(value.toString(), fontWeight = FontWeight.Bold)
                                    TactileChipButton(text = "+", onClick = { onAdjustCount(key, 1) })
                                }
                            }
                        }
                    }
                }
            }
        }

        if (log.calls.isEmpty()) {
            item {
                Card(
                    border = kupdCardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "No calls logged yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tap \"Add Call\" or \"Voice Add Call\" to log calls as you go throughout your shift.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        } else {
            // Newest call first: calls are stored in chronological (append) order, which the
            // DOCX/PDF exports rely on, so only the on-screen order is reversed. Edit/delete/clear
            // actions are keyed by call.id, so they still target the correct entry.
            items(log.calls.asReversed(), key = { it.id }) { call ->
                CallCard(
                    call = call,
                    onEdit = { onEditCall(call) },
                    onDelete = { onDeleteCall(call.id) },
                    onClearNow = { onClearCallNow(call.id) }
                )
            }
        }

        // Bottom copy of the add buttons so they are reachable after scrolling past the last call
        item(key = "add_call_actions_bottom") {
            Spacer(Modifier.height(4.dp))
            AddCallActionRow(onAddCall = onAddCall)
        }

        // Start a new shift day: archives this shift (calls included) and empties the list
        if (log.calls.isNotEmpty()) {
            item(key = "start_fresh") {
                Spacer(Modifier.height(4.dp))
                TactilePrimaryButton(
                    onClick = { showNewShiftDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    style = TactileButtonStyle.Outlined
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Start Fresh: New Shift Day (Clear Calls)")
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showNewShiftDialog) {
        StartNewShiftDialog(
            callCount = log.calls.size,
            onConfirm = {
                showNewShiftDialog = false
                onStartNewShift()
            },
            onDismiss = { showNewShiftDialog = false }
        )
    }
}

/**
 * "Add Call" / "Voice Add Call" button pair. Used at both the top and bottom of the
 * Calls list so both rows share identical handlers, voice trigger, press animation and haptics.
 */
@Composable
private fun AddCallActionRow(onAddCall: (autoVoice: Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        TactilePrimaryButton(
            onClick = { onAddCall(false) },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Add Call")
        }
        TactilePrimaryButton(
            onClick = { onAddCall(true) },
            modifier = Modifier.weight(1f),
            style = TactileButtonStyle.Tonal
        ) {
            Icon(Icons.Default.Mic, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Voice Add Call")
        }
    }
}

@Composable
private fun CallCard(
    call: CallEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClearNow: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    Card(

        border = kupdCardBorder(),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${call.timeIn.ifBlank { "----" }} – ${call.timeOut.ifBlank { "Active" }}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (call.callType.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = call.callType,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (call.dispositionCode.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = call.dispositionCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            if (call.calledOutAs.isNotBlank() || call.location.isNotBlank()) {
                Text(
                    text = listOfNotNull(
                        call.calledOutAs.takeIf { it.isNotBlank() },
                        call.location.takeIf { it.isNotBlank() }
                    ).joinToString(" @ "),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (call.person.isNotBlank()) {
                Text("Person: ${call.person}", style = MaterialTheme.typography.bodySmall)
            }
            if (call.description.isNotBlank()) {
                Text(call.description, style = MaterialTheme.typography.bodySmall)
            }
            if (call.howHandled.isNotBlank()) {
                Text("Handled: ${call.howHandled}", style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (call.timeOut.isBlank()) {
                    TactileChipButton(
                        text = "Clear Now",
                        onClick = onClearNow,
                        leadingIcon = Icons.Default.CheckCircle,
                        haptic = TactileHaptic.Confirm
                    )
                    Spacer(Modifier.width(8.dp))
                }
                TactileIconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit call")
                }
                TactileIconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete call", tint = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this call?") },
            confirmButton = {
                TactilePrimaryButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = {
                TactilePrimaryButton(
                    onClick = { confirmDelete = false },
                    style = TactileButtonStyle.Text,
                    haptic = TactileHaptic.Tick
                ) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CallEditorPanel(
    call: CallEntry,
    savedLocations: List<String>,
    voiceState: VoiceUiState,
    focusRequesters: Map<VoiceFieldId, FocusRequester>,
    bringIntoViewRequesters: Map<VoiceFieldId, BringIntoViewRequester>,
    onUpdate: ((CallEntry) -> CallEntry) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    onMicClick: (VoiceFieldId, String) -> Unit,
    onNextBlank: (VoiceFieldId) -> Unit,
    onToggleAutoAdvance: (Boolean) -> Unit,
    onSkipVoiceField: () -> Unit,
    onStopVoice: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Pinned Top Action Bar (always clickable)
        Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                TactileChipButton(text = "Cancel", onClick = onDismiss)
                Text(
                    text = "Call Entry",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TactilePrimaryButton(onClick = onSave) {
                    Text("Save Call")
                }
            }
        }
        HorizontalDivider()

        // Scrollable Call Form
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VoiceListeningBanner(
                voiceState = voiceState,
                onToggleAutoAdvance = onToggleAutoAdvance,
                onSkipField = onSkipVoiceField,
                onStop = onStopVoice
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                VoiceOutlinedField(
                    value = call.timeIn,
                    onValueChange = { v -> onUpdate { it.copy(timeIn = v.take(4)) } },
                    label = "Time In",
                    fieldId = VoiceFieldId.CALL_TIME_IN,
                    voiceState = voiceState,
                    onMicClick = onMicClick,
                    onNextBlank = { onNextBlank(VoiceFieldId.CALL_TIME_IN) },
                    placeholder = "HHMM",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    focusRequester = focusRequesters.getValue(VoiceFieldId.CALL_TIME_IN),
                    bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.CALL_TIME_IN),
                    trailingExtra = {
                        TactileIconButton(onClick = { onUpdate { it.copy(timeIn = DailyLogDocument.nowMilitary()) } }) {
                            Icon(Icons.Default.Schedule, contentDescription = "Now")
                        }
                    }
                )
                VoiceOutlinedField(
                    value = call.timeOut,
                    onValueChange = { v -> onUpdate { it.copy(timeOut = v.take(4)) } },
                    label = "Time Out",
                    fieldId = VoiceFieldId.CALL_TIME_OUT,
                    voiceState = voiceState,
                    onMicClick = onMicClick,
                    onNextBlank = { onNextBlank(VoiceFieldId.CALL_TIME_OUT) },
                    placeholder = "HHMM",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                    focusRequester = focusRequesters.getValue(VoiceFieldId.CALL_TIME_OUT),
                    bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.CALL_TIME_OUT),
                    trailingExtra = {
                        TactileIconButton(onClick = { onUpdate { it.copy(timeOut = DailyLogDocument.nowMilitary()) } }) {
                            Icon(Icons.Default.Schedule, contentDescription = "Now")
                        }
                    }
                )
            }

            // Called Out As (Type) — Official Form Dropdown + Wrapped Chips
            FormCodeDropdownWithChips(
                label = "Called Out As (Type)",
                selectedCode = call.callType,
                options = CallTypeOption.entries.map { it.code to it.label },
                voiceFieldId = VoiceFieldId.CALL_CALLED_OUT_AS,
                voiceState = voiceState,
                onSelectCode = { code -> onUpdate { it.copy(callType = code) } },
                onMicClick = onMicClick
            )

            VoiceOutlinedField(
                value = call.calledOutAs,
                onValueChange = { v -> onUpdate { it.copy(calledOutAs = v) } },
                label = "Call Nature / Details (Optional)",
                fieldId = VoiceFieldId.CALL_CALLED_OUT_AS,
                voiceState = voiceState,
                onMicClick = onMicClick,
                onNextBlank = { onNextBlank(VoiceFieldId.CALL_CALLED_OUT_AS) },
                placeholder = "e.g. Disturbance, Unlock, Fire Alarm",
                focusRequester = focusRequesters.getValue(VoiceFieldId.CALL_CALLED_OUT_AS),
                bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.CALL_CALLED_OUT_AS)
            )

            VoiceOutlinedField(
                value = call.location,
                onValueChange = { v -> onUpdate { it.copy(location = v) } },
                label = "Location",
                fieldId = VoiceFieldId.CALL_LOCATION,
                voiceState = voiceState,
                onMicClick = onMicClick,
                onNextBlank = { onNextBlank(VoiceFieldId.CALL_LOCATION) },
                focusRequester = focusRequesters.getValue(VoiceFieldId.CALL_LOCATION),
                bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.CALL_LOCATION)
            )
            if (savedLocations.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    savedLocations.take(8).forEach { loc ->
                        TactileChipButton(
                            text = loc,
                            selected = call.location == loc,
                            onClick = { onUpdate { it.copy(location = loc) } }
                        )
                    }
                }
            }

            VoiceOutlinedField(
                value = call.person,
                onValueChange = { v -> onUpdate { it.copy(person = v) } },
                label = "Person Involved / RP / Assisting",
                fieldId = VoiceFieldId.CALL_PERSON,
                voiceState = voiceState,
                onMicClick = onMicClick,
                onNextBlank = { onNextBlank(VoiceFieldId.CALL_PERSON) },
                focusRequester = focusRequesters.getValue(VoiceFieldId.CALL_PERSON),
                bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.CALL_PERSON)
            )

            VoiceOutlinedField(
                value = call.description,
                onValueChange = { v -> onUpdate { it.copy(description = v) } },
                label = "Description / PC / RS",
                fieldId = VoiceFieldId.CALL_DESCRIPTION,
                voiceState = voiceState,
                onMicClick = onMicClick,
                onNextBlank = { onNextBlank(VoiceFieldId.CALL_DESCRIPTION) },
                singleLine = false,
                capitalization = KeyboardCapitalization.Sentences,
                focusRequester = focusRequesters.getValue(VoiceFieldId.CALL_DESCRIPTION),
                bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.CALL_DESCRIPTION)
            )

            // How Handled (Disposition Code) — Official Form Dropdown + Wrapped Chips
            FormCodeDropdownWithChips(
                label = "How Handled (Disposition Code)",
                selectedCode = call.dispositionCode,
                options = DispositionOption.entries.map { it.code to it.label },
                voiceFieldId = VoiceFieldId.CALL_DISPOSITION,
                voiceState = voiceState,
                onSelectCode = { code -> onUpdate { it.copy(dispositionCode = code) } },
                onMicClick = onMicClick
            )

            VoiceOutlinedField(
                value = call.howHandled,
                onValueChange = { v -> onUpdate { it.copy(howHandled = v) } },
                label = "Additional Handling Notes (Optional)",
                fieldId = VoiceFieldId.CALL_HOW_HANDLED,
                voiceState = voiceState,
                onMicClick = onMicClick,
                onNextBlank = {},
                singleLine = false,
                capitalization = KeyboardCapitalization.Sentences,
                focusRequester = focusRequesters.getValue(VoiceFieldId.CALL_HOW_HANDLED),
                bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.CALL_HOW_HANDLED)
            )

            Spacer(Modifier.height(16.dp))
        }

        // Pinned Bottom Action Bar (always above system nav bar & keyboard)
        HorizontalDivider()
        Surface(tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                TactileChipButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                TactilePrimaryButton(
                    onClick = onSave,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save Call")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FormCodeDropdownWithChips(
    label: String,
    selectedCode: String,
    options: List<Pair<String, String>>,
    voiceFieldId: VoiceFieldId,
    voiceState: VoiceUiState,
    onSelectCode: (String) -> Unit,
    onMicClick: (VoiceFieldId, String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedOption = options.firstOrNull { it.first.equals(selectedCode, ignoreCase = true) }
    val displayText = if (selectedOption != null) {
        "${selectedOption.first} — ${selectedOption.second}"
    } else {
        selectedCode
    }
    val isVoiceTarget = voiceState.isListening && voiceState.activeField == voiceFieldId

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = displayText,
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                placeholder = { Text("Tap to choose from form list") },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TactileIconButton(onClick = { onMicClick(voiceFieldId, label) }) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice input for $label",
                                tint = if (isVoiceTarget) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    }
                },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { (code, fullLabel) ->
                    val itemSource = remember { MutableInteractionSource() }
                    DropdownMenuItem(
                        text = { Text("$code — $fullLabel") },
                        onClick = {
                            onSelectCode(code)
                            expanded = false
                        },
                        modifier = Modifier.premiumTactilePress(interactionSource = itemSource, pressedScale = 0.97f),
                        interactionSource = itemSource
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            options.forEach { (code, _) ->
                TactileChipButton(
                    text = code,
                    selected = selectedCode.equals(code, ignoreCase = true),
                    onClick = {
                        onSelectCode(if (selectedCode.equals(code, ignoreCase = true)) "" else code)
                    }
                )
            }
        }
    }
}
