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
import com.danielneira.setronomo.data.Song
import com.danielneira.setronomo.domain.Measure
import com.danielneira.setronomo.ui.components.Control
import com.danielneira.setronomo.ui.strings.Strings

/** One song row: its stored name, BPM and measure. The duration is not shown here (R21 is P4.18). */
data class SongRow(val song: Song, val name: String, val bpm: Int, val measure: Measure)

/** Maps the setlist's songs, in stored order, to rows; every value is exactly as stored (R6). */
fun songRows(songs: List<Song>): List<SongRow> =
    songs.map { SongRow(it, it.name, it.bpm, it.measure) }

/** The row's painted text: name, BPM and measure, separated by a middle dot. */
fun songRowVisible(row: SongRow): String =
    "${row.name} · ${Strings.Format.bpm(row.bpm)} · ${Strings.Format.measure(row.measure)}"

/**
 * The songs inside one setlist. Stateless: a tap on a row loads that song (R6), and edit and
 * delete are handed up; the host shows the edit dialog and the R20 `songDeleteConfirm` dialog,
 * so Cancel changes nothing here.
 */
@Composable
fun SetlistDetailScreen(
    rows: List<SongRow>,
    onLoad: (Song) -> Unit,
    onEdit: (Song) -> Unit,
    onDelete: (Song) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (rows.isEmpty()) {
            Text(Strings.Songs.EMPTY)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows, key = { it.song.id }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Control(
                            label = Strings.Songs.load(row.name),
                            visible = songRowVisible(row),
                            onPress = { onLoad(row.song) },
                        )
                        Control(label = Strings.Songs.edit(row.name), visible = "✎", onPress = { onEdit(row.song) })
                        Control(label = Strings.Songs.remove(row.name), visible = "✕", onPress = { onDelete(row.song) })
                    }
                }
            }
        }
    }
}
