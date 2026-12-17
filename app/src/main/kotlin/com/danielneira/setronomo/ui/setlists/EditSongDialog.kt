package com.danielneira.setronomo.ui.setlists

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
import com.danielneira.setronomo.data.Song
import com.danielneira.setronomo.ui.components.Control
import com.danielneira.setronomo.ui.metronome.SaveSongSubmit
import com.danielneira.setronomo.ui.metronome.saveSongSubmit
import com.danielneira.setronomo.ui.strings.Strings

/** What pressing Save does in the edit form: the name rule is R5's, shared with the save form. */
fun editSongSubmit(raw: String): SaveSongSubmit = saveSongSubmit(raw)

/**
 * Edit form for a song's name (R5). BPM and measure are not editable here; [onSave] hands up
 * only the validated name, and the host writes it through the repository. Duration is P4.18's.
 */
@Composable
fun EditSongDialog(
    song: Song,
    onSave: (name: String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by remember(song.id) { mutableStateOf(song.name) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onCancel,
        title = { Text(Strings.Songs.editTitle(song.name)) },
        text = {
            Column {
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
                    when (val submit = editSongSubmit(name)) {
                        is SaveSongSubmit.Accepted -> onSave(submit.name)
                        is SaveSongSubmit.Rejected -> error = submit.message
                    }
                },
            )
        },
        dismissButton = { Control(label = Strings.Common.CANCEL, onPress = onCancel) },
    )
}
