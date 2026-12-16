package com.danielneira.setronomo.ui.setlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.danielneira.setronomo.data.Setlist
import com.danielneira.setronomo.data.Song
import com.danielneira.setronomo.ui.components.Control
import com.danielneira.setronomo.ui.strings.Strings

/** One row of the list: the setlist and its live song count (R19). */
data class SetlistRow(val setlist: Setlist, val songCount: Int)

/** Pairs each setlist with the number of songs it holds in [songsBySetlist]; no entry is zero. */
fun setlistRows(setlists: List<Setlist>, songsBySetlist: Map<String, List<Song>>): List<SetlistRow> =
    setlists.map { SetlistRow(it, songsBySetlist[it.id]?.size ?: 0) }

/**
 * The setlists list. Stateless: create, open, rename and delete are handed up; the host shows
 * [SetlistNameDialog] and the R20 `ConfirmDialog`, so Cancel changes nothing here.
 */
@Composable
fun SetlistsScreen(
    rows: List<SetlistRow>,
    onCreate: () -> Unit,
    onOpen: (Setlist) -> Unit,
    onRename: (Setlist) -> Unit,
    onDelete: (SetlistRow) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Control(label = Strings.Setlists.CREATE, onPress = onCreate)
        if (rows.isEmpty()) {
            Text(Strings.Setlists.EMPTY)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows, key = { it.setlist.id }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Control(
                            label = Strings.Setlists.open(row.setlist.name),
                            visible = "${row.setlist.name} · ${Strings.Setlists.songCount(row.songCount)}",
                            onPress = { onOpen(row.setlist) },
                        )
                        Control(label = Strings.Setlists.rename(row.setlist.name), visible = "✎", onPress = { onRename(row.setlist) })
                        Control(label = Strings.Setlists.remove(row.setlist.name), visible = "✕", onPress = { onDelete(row) })
                    }
                }
            }
        }
    }
}
