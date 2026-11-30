package edu.ku.kupd.dailylog.ui.screens

import edu.ku.kupd.dailylog.ui.theme.kupdCardBorder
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import edu.ku.kupd.dailylog.model.DailyLogDocument
import edu.ku.kupd.dailylog.model.PersistedAppState
import edu.ku.kupd.dailylog.ui.components.TactileButtonStyle
import edu.ku.kupd.dailylog.ui.components.TactileChipButton
import edu.ku.kupd.dailylog.ui.components.TactileHaptic
import edu.ku.kupd.dailylog.ui.components.TactileIconButton
import edu.ku.kupd.dailylog.ui.components.TactilePrimaryButton
import edu.ku.kupd.dailylog.ui.components.VoiceOutlinedField
import edu.ku.kupd.dailylog.voice.VoiceFieldId
import edu.ku.kupd.dailylog.voice.VoiceUiState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShiftSetupScreen(
    appState: PersistedAppState,
    voiceState: VoiceUiState,
    focusRequesters: Map<VoiceFieldId, FocusRequester>,
    bringIntoViewRequesters: Map<VoiceFieldId, BringIntoViewRequester>,
    onUpdateLog: ((DailyLogDocument) -> DailyLogDocument) -> Unit,
    onSelectVehicle: (String) -> Unit,
    onVoiceFillBlanks: () -> Unit,
    onMicClick: (VoiceFieldId, String) -> Unit,
    onNextBlank: (VoiceFieldId) -> Unit,
    onStartNewShift: () -> Unit
) {
    val log = appState.currentLog
    val savedVehicles = appState.savedVehicles.values.sortedByDescending { it.lastUsedEpochMs }
    var showNewShiftDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TactilePrimaryButton(
            onClick = onVoiceFillBlanks,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Mic, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Voice Fill Blank Fields (Auto-Skip)")
        }

        if (savedVehicles.isNotEmpty()) {
            Card(
                border = kupdCardBorder(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Remembered Vehicles (loads mileage & checks)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        savedVehicles.forEach { veh ->
                            val selected = veh.vehicleNumber.equals(log.vehicleNumber.trim(), ignoreCase = true)
                            val mi = if (veh.lastMileage.isNotBlank()) " (${veh.lastMileage} mi)" else ""
                            TactileChipButton(
                                text = "Veh #${veh.vehicleNumber}$mi",
                                selected = selected,
                                onClick = { onSelectVehicle(veh.vehicleNumber) }
                            )
                        }
                    }
                }
            }
        }

        VoiceOutlinedField(
            value = log.date,
            onValueChange = { v -> onUpdateLog { it.copy(date = v) } },
            label = "Date",
            fieldId = VoiceFieldId.DATE,
            voiceState = voiceState,
            onMicClick = onMicClick,
            onNextBlank = { onNextBlank(VoiceFieldId.DATE) },
            placeholder = "MM/DD/YYYY",
            keyboardType = KeyboardType.Text,
            focusRequester = focusRequesters.getValue(VoiceFieldId.DATE),
            bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.DATE),
            trailingExtra = {
                TactileIconButton(onClick = { onUpdateLog { it.copy(date = DailyLogDocument.todayFormatted()) } }) {
                    Icon(Icons.Default.Today, contentDescription = "Set Today")
                }
            }
        )

        VoiceOutlinedField(
            value = log.vehicleNumber,
            onValueChange = { onSelectVehicle(it) },
            label = "Vehicle #",
            fieldId = VoiceFieldId.VEHICLE_NUMBER,
            voiceState = voiceState,
            onMicClick = onMicClick,
            onNextBlank = { onNextBlank(VoiceFieldId.VEHICLE_NUMBER) },
            placeholder = "e.g. 42",
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.Characters,
            focusRequester = focusRequesters.getValue(VoiceFieldId.VEHICLE_NUMBER),
            bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.VEHICLE_NUMBER)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            VoiceOutlinedField(
                value = log.district,
                onValueChange = { v -> onUpdateLog { it.copy(district = v) } },
                label = "District #",
                fieldId = VoiceFieldId.DISTRICT,
                voiceState = voiceState,
                onMicClick = onMicClick,
                onNextBlank = { onNextBlank(VoiceFieldId.DISTRICT) },
                modifier = Modifier.weight(1f),
                focusRequester = focusRequesters.getValue(VoiceFieldId.DISTRICT),
                bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.DISTRICT)
            )
            VoiceOutlinedField(
                value = log.shift,
                onValueChange = { v -> onUpdateLog { it.copy(shift = v) } },
                label = "Shift",
                fieldId = VoiceFieldId.SHIFT,
                voiceState = voiceState,
                onMicClick = onMicClick,
                onNextBlank = { onNextBlank(VoiceFieldId.SHIFT) },
                placeholder = "Days / Mids / Graves",
                modifier = Modifier.weight(1f),
                focusRequester = focusRequesters.getValue(VoiceFieldId.SHIFT),
                bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.SHIFT)
            )
        }

        VoiceOutlinedField(
            value = log.officerName,
            onValueChange = { v ->
                onUpdateLog {
                    it.copy(
                        officerName = v,
                        officerSignature = if (it.officerSignature.isBlank() || it.officerSignature == it.officerName) v else it.officerSignature
                    )
                }
            },
            label = "Officer Name",
            fieldId = VoiceFieldId.OFFICER_NAME,
            voiceState = voiceState,
            onMicClick = onMicClick,
            onNextBlank = { onNextBlank(VoiceFieldId.OFFICER_NAME) },
            focusRequester = focusRequesters.getValue(VoiceFieldId.OFFICER_NAME),
            bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.OFFICER_NAME)
        )

        VoiceOutlinedField(
            value = log.esn,
            onValueChange = { v ->
                onUpdateLog {
                    it.copy(
                        esn = v,
                        officerSignatureEsn = if (it.officerSignatureEsn.isBlank() || it.officerSignatureEsn == it.esn) v else it.officerSignatureEsn
                    )
                }
            },
            label = "ESN #",
            fieldId = VoiceFieldId.ESN,
            voiceState = voiceState,
            onMicClick = onMicClick,
            onNextBlank = { onNextBlank(VoiceFieldId.ESN) },
            keyboardType = KeyboardType.Number,
            focusRequester = focusRequesters.getValue(VoiceFieldId.ESN),
            bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.ESN)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            VoiceOutlinedField(
                value = log.beginningMileage,
                onValueChange = { v -> onUpdateLog { it.copy(beginningMileage = v) } },
                label = "Beginning Mileage",
                fieldId = VoiceFieldId.BEGINNING_MILEAGE,
                voiceState = voiceState,
                onMicClick = onMicClick,
                onNextBlank = { onNextBlank(VoiceFieldId.BEGINNING_MILEAGE) },
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f),
                focusRequester = focusRequesters.getValue(VoiceFieldId.BEGINNING_MILEAGE),
                bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.BEGINNING_MILEAGE)
            )
            VoiceOutlinedField(
                value = log.endingMileage,
                onValueChange = { v -> onUpdateLog { it.copy(endingMileage = v) } },
                label = "Ending Mileage",
                fieldId = VoiceFieldId.ENDING_MILEAGE,
                voiceState = voiceState,
                onMicClick = onMicClick,
                onNextBlank = { onNextBlank(VoiceFieldId.ENDING_MILEAGE) },
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f),
                focusRequester = focusRequesters.getValue(VoiceFieldId.ENDING_MILEAGE),
                bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.ENDING_MILEAGE)
            )
        }

        Spacer(Modifier.height(4.dp))
        TactilePrimaryButton(
            onClick = { showNewShiftDialog = true },
            modifier = Modifier.fillMaxWidth(),
            style = TactileButtonStyle.Outlined
        ) {
            Icon(Icons.Default.AddCircleOutline, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Start New Shift (Archive Current & Roll Mileage)")
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showNewShiftDialog) {
        AlertDialog(
            onDismissRequest = { showNewShiftDialog = false },
            title = { Text("Start New Shift?") },
            text = {
                Text(
                    "Your current shift will be saved in History. Today's date will be set, your Name/ESN/Vehicle checkboxes will stay remembered, and Beginning Mileage will roll forward from Ending Mileage."
                )
            },
            confirmButton = {
                TactilePrimaryButton(onClick = {
                    showNewShiftDialog = false
                    onStartNewShift()
                }) {
                    Text("Start New Shift")
                }
            },
            dismissButton = {
                TactilePrimaryButton(
                    onClick = { showNewShiftDialog = false },
                    style = TactileButtonStyle.Text,
                    haptic = TactileHaptic.Tick
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
