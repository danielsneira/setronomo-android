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
import com.danielneira.setronomo.ui.components.Control
import com.danielneira.setronomo.ui.strings.Strings

/** What pressing Save does with the typed setlist name. */
sealed interface SetlistNameSubmit {
    data class Accepted(val name: String) : SetlistNameSubmit

    data class Rejected(val message: String) : SetlistNameSubmit
}

/** A setlist name is trimmed and must not be empty. */
fun setlistNameSubmit(raw: String): SetlistNameSubmit {
    val name = raw.trim()
    return if (name.isEmpty()) SetlistNameSubmit.Rejected(Strings.Setlists.EMPTY_NAME) else SetlistNameSubmit.Accepted(name)
}

/** Create (title [title], empty [initial]) or rename (seeded with the current name). */
@Composable
fun SetlistNameDialog(
    title: String,
    initial: String,
    onSave: (name: String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    label = { Text(Strings.Setlists.NAME_FIELD) },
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
                    when (val submit = setlistNameSubmit(text)) {
                        is SetlistNameSubmit.Accepted -> onSave(submit.name)
                        is SetlistNameSubmit.Rejected -> error = submit.message
                    }
                },
            )
        },
        dismissButton = { Control(label = Strings.Common.CANCEL, onPress = onCancel) },
    )
}
