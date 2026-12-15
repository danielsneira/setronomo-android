package com.danielneira.setronomo.ui.metronome

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.danielneira.setronomo.domain.BpmEntryResult
import com.danielneira.setronomo.domain.parseBpmEntry
import com.danielneira.setronomo.ui.components.Control
import com.danielneira.setronomo.ui.strings.Strings

/** What pressing Set does with the typed text (R1). */
sealed interface BpmEntrySubmit {
    /** Hand up the clamped BPM; the screen shows the clamped value. */
    data class Accepted(val bpm: Int) : BpmEntrySubmit

    /** Keep the BPM in force: reset the field to [resetText] and show [message]. */
    data class Rejected(val resetText: String, val message: String) : BpmEntrySubmit
}

/** R1: out-of-range clamps; empty or non-numeric keeps [current] and resets the field to it. */
fun bpmEntrySubmit(raw: String, current: Int): BpmEntrySubmit = when (val result = parseBpmEntry(raw)) {
    is BpmEntryResult.Accepted -> BpmEntrySubmit.Accepted(result.bpm)
    BpmEntryResult.Rejected -> BpmEntrySubmit.Rejected(current.toString(), Strings.BpmEntry.REJECTED)
}

/** The readout's entry point: a field seeded with the current BPM, Set and Cancel. */
@Composable
fun BpmEntryDialog(
    currentBpm: Int,
    onSet: (bpm: Int) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember { mutableStateOf(currentBpm.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onCancel,
        title = { Text(Strings.BpmEntry.TITLE) },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    label = { Text(Strings.BpmEntry.FIELD) },
                    isError = error != null,
                    supportingText = error?.let { message -> { Text(message) } },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Control(
                label = Strings.Common.SAVE,
                onPress = {
                    when (val submit = bpmEntrySubmit(text, currentBpm)) {
                        is BpmEntrySubmit.Accepted -> onSet(submit.bpm)
                        is BpmEntrySubmit.Rejected -> { text = submit.resetText; error = submit.message }
                    }
                },
            )
        },
        dismissButton = { Control(label = Strings.Common.CANCEL, onPress = onCancel) },
    )
}
