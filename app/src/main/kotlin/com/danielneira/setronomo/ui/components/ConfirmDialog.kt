package com.danielneira.setronomo.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.danielneira.setronomo.ui.strings.Strings

/** What a confirmation dialog says (R20): a title and a sentence naming what goes. */
data class ConfirmContent(val title: String, val message: String)

/** R20: a setlist's dialog names the setlist and the number of songs deleted with it. */
fun setlistDeleteConfirm(name: String, songCount: Int): ConfirmContent =
    ConfirmContent(Strings.Setlists.DELETE_TITLE, Strings.Setlists.deleteMessage(name, songCount))

/** R20: a song's dialog names the song. */
fun songDeleteConfirm(name: String): ConfirmContent =
    ConfirmContent(Strings.Songs.DELETE_TITLE, Strings.Songs.deleteMessage(name))

/**
 * R20's dialog. Only Delete calls [onConfirm]; Cancel and dismissal call [onCancel] and
 * change nothing.
 */
@Composable
fun ConfirmDialog(
    content: ConfirmContent,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onCancel,
        title = { Text(content.title) },
        text = { Text(content.message) },
        confirmButton = { Control(label = Strings.Common.DELETE, onPress = onConfirm) },
        dismissButton = { Control(label = Strings.Common.CANCEL, onPress = onCancel) },
    )
}
