package edu.ku.kupd.dailylog.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import edu.ku.kupd.dailylog.model.CleanDirtyChoice
import edu.ku.kupd.dailylog.model.ConditionChoice
import edu.ku.kupd.dailylog.model.PassFailChoice
import edu.ku.kupd.dailylog.model.YesNoChoice
import edu.ku.kupd.dailylog.ui.theme.kupdCardBorder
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
                IconButton(onClick = { onMicClick(fieldId, label) }) {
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
                        TextButton(onClick = onSkipField) {
                            Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Skip")
                        }
                        IconButton(onClick = onStop) {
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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Auto-skip to next blank field",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Switch(
                        checked = voiceState.autoAdvanceEnabled,
                        onCheckedChange = onToggleAutoAdvance
                    )
                }
            }
        }
    }
}

@Composable
fun PassFailRow(
    label: String,
    value: PassFailChoice,
    onChange: (PassFailChoice) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = value == PassFailChoice.PASS,
                onClick = {
                    onChange(if (value == PassFailChoice.PASS) PassFailChoice.UNSET else PassFailChoice.PASS)
                },
                label = { Text("Pass") }
            )
            FilterChip(
                selected = value == PassFailChoice.FAIL,
                onClick = {
                    onChange(if (value == PassFailChoice.FAIL) PassFailChoice.UNSET else PassFailChoice.FAIL)
                },
                label = { Text("Fail") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )
        }
    }
}

@Composable
fun YesNoRow(
    label: String,
    value: YesNoChoice,
    onChange: (YesNoChoice) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = value == YesNoChoice.YES,
                onClick = {
                    onChange(if (value == YesNoChoice.YES) YesNoChoice.UNSET else YesNoChoice.YES)
                },
                label = { Text("Yes") }
            )
            FilterChip(
                selected = value == YesNoChoice.NO,
                onClick = {
                    onChange(if (value == YesNoChoice.NO) YesNoChoice.UNSET else YesNoChoice.NO)
                },
                label = { Text("No") }
            )
        }
    }
}

@Composable
fun CleanDirtyRow(
    label: String,
    value: CleanDirtyChoice,
    onChange: (CleanDirtyChoice) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = value == CleanDirtyChoice.CLEAN,
                onClick = {
                    onChange(if (value == CleanDirtyChoice.CLEAN) CleanDirtyChoice.UNSET else CleanDirtyChoice.CLEAN)
                },
                label = { Text("Clean") }
            )
            FilterChip(
                selected = value == CleanDirtyChoice.DIRTY,
                onClick = {
                    onChange(if (value == CleanDirtyChoice.DIRTY) CleanDirtyChoice.UNSET else CleanDirtyChoice.DIRTY)
                },
                label = { Text("Dirty") }
            )
        }
    }
}

@Composable
fun ConditionRow(
    label: String,
    value: ConditionChoice,
    onChange: (ConditionChoice) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = value == ConditionChoice.OK,
                onClick = {
                    onChange(if (value == ConditionChoice.OK) ConditionChoice.UNSET else ConditionChoice.OK)
                },
                label = { Text("OK") }
            )
            FilterChip(
                selected = value == ConditionChoice.DAMAGED,
                onClick = {
                    onChange(if (value == ConditionChoice.DAMAGED) ConditionChoice.UNSET else ConditionChoice.DAMAGED)
                },
                label = { Text("Damaged") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )
        }
    }
}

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
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}
