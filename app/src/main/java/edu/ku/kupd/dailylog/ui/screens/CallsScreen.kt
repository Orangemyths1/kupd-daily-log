package edu.ku.kupd.dailylog.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import edu.ku.kupd.dailylog.model.ActivitySummaryCounts
import edu.ku.kupd.dailylog.model.CallEntry
import edu.ku.kupd.dailylog.model.CallTypeOption
import edu.ku.kupd.dailylog.model.DailyLogDocument
import edu.ku.kupd.dailylog.model.DispositionOption
import edu.ku.kupd.dailylog.ui.components.VoiceListeningBanner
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
    onStopVoice: () -> Unit
) {
    var showCounts by remember { mutableStateOf(false) }
    val counts = log.computedCounts()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onAddCall(false) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Call")
                }
                FilledTonalButton(
                    onClick = { onAddCall(true) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Voice Add Call")
                }
            }
        }

        item {
            Card(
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
                        TextButton(onClick = { showCounts = !showCounts }) {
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { onAdjustCount(key, -1) }) { Text("-") }
                                    Text(value.toString(), fontWeight = FontWeight.Bold)
                                    TextButton(onClick = { onAdjustCount(key, 1) }) { Text("+") }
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
            items(log.calls, key = { it.id }) { call ->
                CallCard(
                    call = call,
                    onEdit = { onEditCall(call) },
                    onDelete = { onDeleteCall(call.id) },
                    onClearNow = { onClearCallNow(call.id) }
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (editingCall != null) {
        CallEditorDialog(
            call = editingCall,
            savedLocations = savedLocations,
            voiceState = voiceState,
            focusRequesters = focusRequesters,
            bringIntoViewRequesters = bringIntoViewRequesters,
            onUpdate = onUpdateEditingCall,
            onSave = onSaveEditingCall,
            onDismiss = onDismissEditingCall,
            onMicClick = onMicClick,
            onNextBlank = onNextBlank,
            onToggleAutoAdvance = onToggleAutoAdvance,
            onSkipVoiceField = onSkipVoiceField,
            onStopVoice = onStopVoice
        )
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
                    OutlinedButton(onClick = onClearNow) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear Now")
                    }
                    Spacer(Modifier.width(8.dp))
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit call")
                }
                IconButton(onClick = { confirmDelete = true }) {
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
                Button(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CallEditorDialog(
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
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Call / Activity Entry",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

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
                            IconButton(onClick = { onUpdate { it.copy(timeIn = DailyLogDocument.nowMilitary()) } }) {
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
                            IconButton(onClick = { onUpdate { it.copy(timeOut = DailyLogDocument.nowMilitary()) } }) {
                                Icon(Icons.Default.Schedule, contentDescription = "Now")
                            }
                        }
                    )
                }

                Text("Call Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CallTypeOption.entries.forEach { opt ->
                        FilterChip(
                            selected = call.callType == opt.code,
                            onClick = { onUpdate { it.copy(callType = opt.code) } },
                            label = { Text(opt.code) }
                        )
                    }
                }

                VoiceOutlinedField(
                    value = call.calledOutAs,
                    onValueChange = { v -> onUpdate { it.copy(calledOutAs = v) } },
                    label = "Called Out As (Nature)",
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
                            AssistChip(
                                onClick = { onUpdate { it.copy(location = loc) } },
                                label = { Text(loc) }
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

                Text("Disposition Code", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DispositionOption.entries.forEach { opt ->
                        FilterChip(
                            selected = call.dispositionCode == opt.code,
                            onClick = { onUpdate { it.copy(dispositionCode = opt.code) } },
                            label = { Text(opt.code) }
                        )
                    }
                }

                VoiceOutlinedField(
                    value = call.howHandled,
                    onValueChange = { v -> onUpdate { it.copy(howHandled = v) } },
                    label = "How Call Was Handled",
                    fieldId = VoiceFieldId.CALL_HOW_HANDLED,
                    voiceState = voiceState,
                    onMicClick = onMicClick,
                    onNextBlank = {},
                    singleLine = false,
                    capitalization = KeyboardCapitalization.Sentences,
                    focusRequester = focusRequesters.getValue(VoiceFieldId.CALL_HOW_HANDLED),
                    bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.CALL_HOW_HANDLED)
                )

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onSave) { Text("Save Call") }
                }
            }
        }
    }
}
