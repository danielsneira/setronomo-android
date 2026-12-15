package com.danielneira.setronomo.ui.metronome

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.danielneira.setronomo.domain.Measure
import com.danielneira.setronomo.domain.RejectedSongName
import com.danielneira.setronomo.domain.SongNameError
import com.danielneira.setronomo.domain.ValidSongName
import com.danielneira.setronomo.domain.validateSongName
import com.danielneira.setronomo.ui.components.Control
import com.danielneira.setronomo.ui.strings.Strings

/** What pressing Save does with the typed text: hand up a name, or show a message (R5). */
sealed interface SaveSongSubmit {
    data class Accepted(val name: String) : SaveSongSubmit
    data class Rejected(val message: String) : SaveSongSubmit
}

/** R5: a non-empty trimmed name of at most 60 characters; the copy comes from `Strings`. */
fun saveSongSubmit(raw: String): SaveSongSubmit = when (val result = validateSongName(raw)) {
    is ValidSongName -> SaveSongSubmit.Accepted(result.name)
    is RejectedSongName -> SaveSongSubmit.Rejected(
        when (result.reason) {
            SongNameError.EMPTY -> Strings.SongName.EMPTY
            SongNameError.TOO_LONG -> Strings.SongName.TOO_LONG
        },
    )
}

/**
 * R5's save form. BPM and measure are read-only text, captured once when the dialog opens
 * (`remember` with no key), so a tempo change behind it cannot alter what is saved.
 * Choosing the destination setlist is not this task's: [onSave] receives the name and the
 * captured values.
 */
@Composable
fun SaveSongDialog(
    bpm: Int,
    measure: Measure,
    onSave: (name: String, bpm: Int, measure: Measure) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val capturedBpm = remember { bpm }
    val capturedMeasure = remember { measure }
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onCancel,
        title = { Text(Strings.Common.SAVE) },
        text = {
            Column {
                Text(Strings.Format.bpm(capturedBpm))
                Text(Strings.Format.measure(capturedMeasure))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(Strings.SaveSong.NAME_FIELD) },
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
                    when (val submit = saveSongSubmit(name)) {
                        is SaveSongSubmit.Accepted -> onSave(submit.name, capturedBpm, capturedMeasure)
                        is SaveSongSubmit.Rejected -> error = submit.message
                    }
                },
            )
        },
        dismissButton = { Control(label = Strings.Common.CANCEL, onPress = onCancel) },
    )
}
