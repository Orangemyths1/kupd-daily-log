package edu.ku.kupd.dailylog.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/**
 * Confirmation for starting a new shift day. Shared by the Shift tab's "Start New Shift"
 * button and the Calls tab's "Start Fresh" button; both archive the current shift (calls
 * included) to Past Shifts History and open a fresh log.
 */
@Composable
fun StartNewShiftDialog(
    callCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val callsLine = when (callCount) {
        0 -> "The Calls list will start empty."
        1 -> "Your 1 logged call will be cleared from the Calls tab."
        else -> "Your $callCount logged calls will be cleared from the Calls tab."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start New Shift Day?") },
        text = {
            Text(
                "$callsLine The current shift (calls included) is saved in Past Shifts History " +
                    "on the Submit tab, so you can reopen it later. Today's date will be set, your " +
                    "Name/ESN/Vehicle checks stay remembered, and Beginning Mileage rolls forward " +
                    "from Ending Mileage."
            )
        },
        confirmButton = {
            TactilePrimaryButton(onClick = onConfirm) {
                Text("Start Fresh")
            }
        },
        dismissButton = {
            TactilePrimaryButton(
                onClick = onDismiss,
                style = TactileButtonStyle.Text,
                haptic = TactileHaptic.Tick
            ) {
                Text("Cancel")
            }
        }
    )
}
