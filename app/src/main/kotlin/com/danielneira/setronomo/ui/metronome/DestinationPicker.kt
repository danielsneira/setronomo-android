package com.danielneira.setronomo.ui.metronome

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.danielneira.setronomo.data.Setlist
import com.danielneira.setronomo.ui.components.Control
import com.danielneira.setronomo.ui.strings.Strings

/** Where a save goes (R18, D11). */
sealed interface SaveDestination {
    /** The song is appended to this setlist. */
    data class Target(val setlistId: String) : SaveDestination

    /** Nothing is written; [message] says a setlist has to be picked. */
    data class Rejected(val message: String) : SaveDestination

    /** No setlist exists; the zero-setlist path (P4.17) names one first. */
    data object NeedsNewSetlist : SaveDestination
}

/**
 * R18: exactly one setlist receives the song and asks nothing; two or more need a choice and
 * none is preselected, so [chosenId] of `null` (or an id not in [setlists]) writes nothing;
 * none at all hands off to the naming step. [setlists] is in creation order, as read at save time.
 */
fun resolveDestination(setlists: List<Setlist>, chosenId: String?): SaveDestination = when {
    setlists.isEmpty() -> SaveDestination.NeedsNewSetlist
    setlists.size == 1 -> SaveDestination.Target(setlists.first().id)
    setlists.any { it.id == chosenId } -> SaveDestination.Target(chosenId!!)
    else -> SaveDestination.Rejected(Strings.SaveSong.SETLIST_REQUIRED)
}

/** Whether the picker is shown at all: only with two or more setlists. */
fun destinationPickerVisible(setlists: List<Setlist>): Boolean = setlists.size >= 2

/**
 * Lists every setlist in the order given, with only [chosenId] selected, and `null` selects
 * nothing: there is no default row (D11).
 */
@Composable
fun DestinationPicker(
    setlists: List<Setlist>,
    chosenId: String?,
    onChoose: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!destinationPickerVisible(setlists)) return
    Column(modifier = modifier) {
        Text(Strings.SaveSong.DESTINATION)
        setlists.forEach { setlist ->
            Control(
                label = Strings.SaveSong.into(setlist.name),
                visible = setlist.name,
                selected = setlist.id == chosenId,
                onPress = { onChoose(setlist.id) },
            )
        }
    }
}
