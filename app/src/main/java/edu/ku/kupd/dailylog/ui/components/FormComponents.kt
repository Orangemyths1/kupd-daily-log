package edu.ku.kupd.dailylog.ui.components

import edu.ku.kupd.dailylog.ui.theme.kupdCardBorder
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import edu.ku.kupd.dailylog.model.CleanDirtyChoice
import edu.ku.kupd.dailylog.model.ConditionChoice
import edu.ku.kupd.dailylog.model.PassFailChoice
import edu.ku.kupd.dailylog.model.YesNoChoice
import edu.ku.kupd.dailylog.voice.VoiceFieldId
import edu.ku.kupd.dailylog.voice.VoiceUiState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VoiceOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    fieldId: VoiceFieldId,
    voiceState: VoiceUiState,
    onMicClick: (VoiceFieldId, String) -> Unit,
    onNextBlank: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Words,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    focusRequester: FocusRequester = remember { FocusRequester() },
    bringIntoViewRequester: BringIntoViewRequester = remember { BringIntoViewRequester() },
    trailingExtra: (@Composable () -> Unit)? = null
) {
    val isVoiceTarget = voiceState.isListening && voiceState.activeField == fieldId
    val shape = RoundedCornerShape(12.dp)

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotEmpty()) { { Text(placeholder) } } else null,
        singleLine = singleLine,
        maxLines = maxLines,
        shape = shape,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = capitalization,
            imeAction = if (singleLine) ImeAction.Next else ImeAction.Default
        ),
        keyboardActions = KeyboardActions(
            onNext = { onNextBlank() }
        ),
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                trailingExtra?.invoke()
                TactileIconButton(onClick = { onMicClick(fieldId, label) }) {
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
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .focusRequester(focusRequester)
            .then(
                if (isVoiceTarget) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.secondary, shape)
                } else {
                    Modifier
                }
            )
    )
}

@Composable
fun VoiceListeningBanner(
    voiceState: VoiceUiState,
    onToggleAutoAdvance: (Boolean) -> Unit,
    onSkipField: () -> Unit,
    onStop: () -> Unit
) {
    AnimatedVisibility(visible = voiceState.isListening || voiceState.statusMessage != null) {
        Card(
            border = kupdCardBorder(),
            colors = CardDefaults.cardColors(
                containerColor = if (voiceState.isListening) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = voiceState.statusMessage ?: "Voice ready",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (voiceState.isListening) {
                        TactileChipButton(
                            text = "Skip",
                            onClick = onSkipField,
                            leadingIcon = Icons.Default.SkipNext
                        )
                        Spacer(Modifier.width(4.dp))
                        TactileIconButton(onClick = onStop, haptic = TactileHaptic.Confirm) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop voice", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                if (voiceState.partialText.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "\"${voiceState.partialText}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .premiumTactilePress(
                            onClick = { onToggleAutoAdvance(!voiceState.autoAdvanceEnabled) },
                            pressedScale = 0.98f,
                            shape = RoundedCornerShape(12.dp),
                            role = Role.Switch
                        )
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = "Auto-skip to next blank field",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Switch(
                        checked = voiceState.autoAdvanceEnabled,
                        onCheckedChange = null
                    )
                }
            }
        }
    }
}

/**
 * Two-option inspection toggle (Pass/Fail, Yes/No, Clean/Dirty, OK/Damaged) built from
 * [TactileChipButton]s. Tapping the selected option again clears it back to unset.
 */
@Composable
private fun <T> ChoicePairRow(
    label: String,
    value: T,
    unset: T,
    first: Pair<T, String>,
    second: Pair<T, String>,
    firstAccent: Color,
    secondAccent: Color,
    onChange: (T) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(first to firstAccent, second to secondAccent).forEach { (option, accent) ->
                val (choice, text) = option
                TactileChipButton(
                    text = text,
                    selected = value == choice,
                    accentColor = accent,
                    onClick = { onChange(if (value == choice) unset else choice) }
                )
            }
        }
    }
}

@Composable
fun PassFailRow(
    label: String,
    value: PassFailChoice,
    onChange: (PassFailChoice) -> Unit
) = ChoicePairRow(
    label = label,
    value = value,
    unset = PassFailChoice.UNSET,
    first = PassFailChoice.PASS to "Pass",
    second = PassFailChoice.FAIL to "Fail",
    firstAccent = TactilePositiveGreen,
    secondAccent = TactileNegativeRed,
    onChange = onChange
)

@Composable
fun YesNoRow(
    label: String,
    value: YesNoChoice,
    onChange: (YesNoChoice) -> Unit
) = ChoicePairRow(
    label = label,
    value = value,
    unset = YesNoChoice.UNSET,
    first = YesNoChoice.YES to "Yes",
    second = YesNoChoice.NO to "No",
    firstAccent = TactilePositiveGreen,
    // "No" is not inherently an alert (e.g. "New Damage: No"), so it keeps the theme accent.
    secondAccent = MaterialTheme.colorScheme.primary,
    onChange = onChange
)

@Composable
fun CleanDirtyRow(
    label: String,
    value: CleanDirtyChoice,
    onChange: (CleanDirtyChoice) -> Unit
) = ChoicePairRow(
    label = label,
    value = value,
    unset = CleanDirtyChoice.UNSET,
    first = CleanDirtyChoice.CLEAN to "Clean",
    second = CleanDirtyChoice.DIRTY to "Dirty",
    firstAccent = TactilePositiveGreen,
    secondAccent = TactileNegativeRed,
    onChange = onChange
)

@Composable
fun ConditionRow(
    label: String,
    value: ConditionChoice,
    onChange: (ConditionChoice) -> Unit
) = ChoicePairRow(
    label = label,
    value = value,
    unset = ConditionChoice.UNSET,
    first = ConditionChoice.OK to "OK",
    second = ConditionChoice.DAMAGED to "Damaged",
    firstAccent = TactilePositiveGreen,
    secondAccent = TactileNegativeRed,
    onChange = onChange
)

@Composable
fun CheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .premiumTactilePress(
                onClick = { onCheckedChange(!checked) },
                pressedScale = 0.98f,
                shape = RoundedCornerShape(12.dp),
                role = Role.Checkbox
            )
            .padding(vertical = 4.dp)
    ) {
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(12.dp))
        Spacer(Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}
