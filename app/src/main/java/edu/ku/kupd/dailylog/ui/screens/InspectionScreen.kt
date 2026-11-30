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
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import edu.ku.kupd.dailylog.model.ContrabandCheckState
import edu.ku.kupd.dailylog.model.DailyLogDocument
import edu.ku.kupd.dailylog.model.VehicleInspectionState
import edu.ku.kupd.dailylog.ui.components.CheckboxRow
import edu.ku.kupd.dailylog.ui.components.CleanDirtyRow
import edu.ku.kupd.dailylog.ui.components.ConditionRow
import edu.ku.kupd.dailylog.ui.components.PassFailRow
import edu.ku.kupd.dailylog.ui.components.TactileButtonStyle
import edu.ku.kupd.dailylog.ui.components.TactileChipButton
import edu.ku.kupd.dailylog.ui.components.TactilePrimaryButton
import edu.ku.kupd.dailylog.ui.components.VoiceOutlinedField
import edu.ku.kupd.dailylog.ui.components.YesNoRow
import edu.ku.kupd.dailylog.voice.VoiceFieldId
import edu.ku.kupd.dailylog.voice.VoiceUiState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InspectionScreen(
    log: DailyLogDocument,
    voiceState: VoiceUiState,
    focusRequesters: Map<VoiceFieldId, FocusRequester>,
    bringIntoViewRequesters: Map<VoiceFieldId, BringIntoViewRequester>,
    onUpdateInspection: ((VehicleInspectionState) -> VehicleInspectionState) -> Unit,
    onUpdateContraband: ((ContrabandCheckState) -> ContrabandCheckState) -> Unit,
    onMicClick: (VoiceFieldId, String) -> Unit
) {
    val insp = log.inspection
    val contra = log.contraband

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            border = kupdCardBorder(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = if (log.vehicleNumber.isNotBlank()) {
                        "Auto-saved for Vehicle #${log.vehicleNumber}"
                    } else {
                        "Enter a Vehicle # in Shift tab to save checks per vehicle"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                TactilePrimaryButton(
                    onClick = { onUpdateInspection { it.standardAllPass() } },
                    modifier = Modifier.fillMaxWidth(),
                    style = TactileButtonStyle.Tonal
                ) {
                    Icon(Icons.Default.DoneAll, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Set All Standard Pass / Yes / Clean / OK")
                }
            }
        }

        // Vehicle Condition
        SectionCard(title = "Vehicle Condition") {
            PassFailRow("Headlights", insp.headlights) { v -> onUpdateInspection { it.copy(headlights = v) } }
            PassFailRow("Brake Lights", insp.brakeLights) { v -> onUpdateInspection { it.copy(brakeLights = v) } }
            PassFailRow("Spotlight", insp.spotlight) { v -> onUpdateInspection { it.copy(spotlight = v) } }
            PassFailRow("Emergency Lights", insp.emergencyLights) { v -> onUpdateInspection { it.copy(emergencyLights = v) } }
            PassFailRow("Taillights", insp.taillights) { v -> onUpdateInspection { it.copy(taillights = v) } }
            PassFailRow("Turn Signals", insp.turnSignals) { v -> onUpdateInspection { it.copy(turnSignals = v) } }
            PassFailRow("Sirens / Horn", insp.sirensHorn) { v -> onUpdateInspection { it.copy(sirensHorn = v) } }
            PassFailRow("In-Car Camera", insp.inCarCamera) { v -> onUpdateInspection { it.copy(inCarCamera = v) } }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            CheckboxRow("Exterior Check", insp.exteriorChecked) { v -> onUpdateInspection { it.copy(exteriorChecked = v) } }
            CleanDirtyRow("Exterior Cleanliness", insp.exteriorCleanliness) { v -> onUpdateInspection { it.copy(exteriorCleanliness = v) } }
            YesNoRow("Exterior New Damage", insp.exteriorNewDamage) { v -> onUpdateInspection { it.copy(exteriorNewDamage = v) } }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            CheckboxRow("Interior Check", insp.interiorChecked) { v -> onUpdateInspection { it.copy(interiorChecked = v) } }
            CleanDirtyRow("Interior Cleanliness", insp.interiorCleanliness) { v -> onUpdateInspection { it.copy(interiorCleanliness = v) } }
            YesNoRow("Interior New Damage", insp.interiorNewDamage) { v -> onUpdateInspection { it.copy(interiorNewDamage = v) } }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            CheckboxRow("Repair Request", insp.repairRequest) { v -> onUpdateInspection { it.copy(repairRequest = v) } }
            Spacer(Modifier.height(6.dp))
            VoiceOutlinedField(
                value = insp.describeNewDamage,
                onValueChange = { v -> onUpdateInspection { it.copy(describeNewDamage = v) } },
                label = "Describe New Damage",
                fieldId = VoiceFieldId.DESCRIBE_NEW_DAMAGE,
                voiceState = voiceState,
                onMicClick = onMicClick,
                onNextBlank = {},
                singleLine = false,
                focusRequester = focusRequesters.getValue(VoiceFieldId.DESCRIBE_NEW_DAMAGE),
                bringIntoViewRequester = bringIntoViewRequesters.getValue(VoiceFieldId.DESCRIBE_NEW_DAMAGE)
            )
            Spacer(Modifier.height(6.dp))
            CheckboxRow(
                "BWC Vehicle Inspection / Upload Video End of Shift",
                insp.bwcVehicleInspection
            ) { v -> onUpdateInspection { it.copy(bwcVehicleInspection = v) } }
        }

        // Weapons & Tactical
        SectionCard(title = "Weapons & Tactical") {
            YesNoRow("Patrol Rifle", insp.patrolRifle) { v -> onUpdateInspection { it.copy(patrolRifle = v) } }
            YesNoRow("Door Rifle Mag", insp.doorRifleMag) { v -> onUpdateInspection { it.copy(doorRifleMag = v) } }
            YesNoRow("Go Bag", insp.goBag) { v -> onUpdateInspection { it.copy(goBag = v) } }
        }

        // Equipment Inspection
        SectionCard(title = "Equipment Inspection") {
            YesNoRow("Fuelman Card", insp.fuelmanCard) { v -> onUpdateInspection { it.copy(fuelmanCard = v) } }
            YesNoRow("Flashlight / Charger", insp.flashlightCharger) { v -> onUpdateInspection { it.copy(flashlightCharger = v) } }
            YesNoRow("Snow Brush / Scraper", insp.snowBrushScraper) { v -> onUpdateInspection { it.copy(snowBrushScraper = v) } }
            YesNoRow("Fire Extinguisher", insp.fireExtinguisher) { v -> onUpdateInspection { it.copy(fireExtinguisher = v) } }
            YesNoRow("Summons Book", insp.summonsBook) { v -> onUpdateInspection { it.copy(summonsBook = v) } }
            YesNoRow("Ez Cutters", insp.ezCutters) { v -> onUpdateInspection { it.copy(ezCutters = v) } }
            YesNoRow("Road Cones", insp.roadCones) { v -> onUpdateInspection { it.copy(roadCones = v) } }
            OutlinedTextField(
                value = insp.roadConesCount,
                onValueChange = { v -> onUpdateInspection { it.copy(roadConesCount = v) } },
                label = { Text("Road Cones #") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            YesNoRow("Blank Forms Binder", insp.blankFormsBinder) { v -> onUpdateInspection { it.copy(blankFormsBinder = v) } }
            YesNoRow("Measurement", insp.measurement) { v -> onUpdateInspection { it.copy(measurement = v) } }
            YesNoRow("AED", insp.aed) { v -> onUpdateInspection { it.copy(aed = v) } }
            YesNoRow("Barrier Tape", insp.barrierTape) { v -> onUpdateInspection { it.copy(barrierTape = v) } }
            YesNoRow("Glass Breaker", insp.glassBreaker) { v -> onUpdateInspection { it.copy(glassBreaker = v) } }
            YesNoRow("First Aid Kit", insp.firstAidKit) { v -> onUpdateInspection { it.copy(firstAidKit = v) } }
            YesNoRow("Latent Print Kit", insp.latentPrintKit) { v -> onUpdateInspection { it.copy(latentPrintKit = v) } }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("MDC #", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("2", "3", "4", "5", "6", "7", "8").forEach { num ->
                    TactileChipButton(
                        text = num,
                        selected = insp.mdcNumber == num,
                        onClick = {
                            onUpdateInspection { it.copy(mdcNumber = if (it.mdcNumber == num) "" else num) }
                        }
                    )
                }
            }
            YesNoRow("MDC Present", insp.mdcPresent) { v -> onUpdateInspection { it.copy(mdcPresent = v) } }
            ConditionRow("MDC Condition", insp.mdcCondition) { v -> onUpdateInspection { it.copy(mdcCondition = v) } }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            YesNoRow("Radar / Remote Unit", insp.radarUnit) { v -> onUpdateInspection { it.copy(radarUnit = v) } }
            ConditionRow("Radar Condition", insp.radarCondition) { v -> onUpdateInspection { it.copy(radarCondition = v) } }
            YesNoRow("Tuning Forks", insp.radarForks) { v -> onUpdateInspection { it.copy(radarForks = v) } }
            YesNoRow("Function Check", insp.radarFunctionCheck) { v -> onUpdateInspection { it.copy(radarFunctionCheck = v) } }
        }

        // Contraband Check
        SectionCard(title = "Contraband Check") {
            YesNoRow("Beginning Shift", contra.beginningShift) { v -> onUpdateContraband { it.copy(beginningShift = v) } }
            YesNoRow("Before Transport #1", contra.beforeTransport1) { v -> onUpdateContraband { it.copy(beforeTransport1 = v) } }
            YesNoRow("After Transport #1", contra.afterTransport1) { v -> onUpdateContraband { it.copy(afterTransport1 = v) } }
            YesNoRow("Before Transport #2", contra.beforeTransport2) { v -> onUpdateContraband { it.copy(beforeTransport2 = v) } }
            YesNoRow("After Transport #2", contra.afterTransport2) { v -> onUpdateContraband { it.copy(afterTransport2 = v) } }
            YesNoRow("Ending Shift", contra.endingShift) { v -> onUpdateContraband { it.copy(endingShift = v) } }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        border = kupdCardBorder(),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}
