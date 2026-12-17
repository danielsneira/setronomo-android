package com.danielneira.setronomo.ui.setlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.danielneira.setronomo.data.Song
import com.danielneira.setronomo.domain.Measure
import com.danielneira.setronomo.ui.components.Control
import com.danielneira.setronomo.ui.metronome.startStopLabel
import com.danielneira.setronomo.ui.strings.Strings

/** One song row: its stored name, BPM and measure. The duration is not shown here (R21 is P4.18). */
data class SongRow(val song: Song, val name: String, val bpm: Int, val measure: Measure)

/** Maps the setlist's songs, in stored order, to rows; every value is exactly as stored (R6). */
fun songRows(songs: List<Song>): List<SongRow> =
    songs.map { SongRow(it, it.name, it.bpm, it.measure) }

/** The row's painted text: name, BPM and measure, separated by a middle dot. */
fun songRowVisible(row: SongRow): String =
    "${row.name} · ${Strings.Format.bpm(row.bpm)} · ${Strings.Format.measure(row.measure)}"

/** R13: the first row has no row above it, so its up control is disabled. */
fun canMoveUp(index: Int): Boolean = index > 0

/** R13: the last row has no row below it, so its down control is disabled. */
fun canMoveDown(index: Int, count: Int): Boolean = index < count - 1

/** The current song is the one the session has loaded, matched by id and never by name (R6). */
fun isCurrent(song: Song, currentId: String?): Boolean = currentId != null && song.id == currentId

/**
 * R14: the song advance loads, the one after [currentId] in stored order. `null` when there is no
 * current song (or it is not in the list) or when it is the last song, which disables advance.
 */
fun advanceTarget(songs: List<Song>, currentId: String?): Song? {
    val index = songs.indexOfFirst { it.id == currentId }
    return if (index < 0) null else songs.getOrNull(index + 1)
}

/**
 * The songs inside one setlist. Stateless: a tap on a row loads that song (R6), and edit, delete,
 * move and advance are handed up; the host shows the edit dialog and the R20 `songDeleteConfirm`
 * dialog, so Cancel changes nothing here. Advance hands up the target from [advanceTarget].
 * Start/Stop is the one session's own control ([running], [onStartStop]), so it acts on the same
 * session as the metronome route and keeps BPM, measure and beat index (R12).
 */
@Composable
fun SetlistDetailScreen(
    rows: List<SongRow>,
    onLoad: (Song) -> Unit,
    onEdit: (Song) -> Unit,
    onDelete: (Song) -> Unit,
    onMoveUp: (Song) -> Unit,
    onMoveDown: (Song) -> Unit,
    onAdvance: (Song) -> Unit,
    modifier: Modifier = Modifier,
    currentSongId: String? = null,
    running: Boolean = false,
    onStartStop: () -> Unit = {},
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Control(label = startStopLabel(running), onPress = onStartStop, modifier = Modifier.fillMaxWidth())
        if (rows.isEmpty()) {
            Text(Strings.Songs.EMPTY)
        } else {
            val next = advanceTarget(rows.map { it.song }, currentSongId)
            Control(label = Strings.Songs.ADVANCE, disabled = next == null, onPress = { next?.let(onAdvance) })
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(rows, key = { _, row -> row.song.id }) { index, row ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Control(
                                label = Strings.Songs.load(row.name),
                                visible = songRowVisible(row),
                                selected = isCurrent(row.song, currentSongId),
                                onPress = { onLoad(row.song) },
                            )
                            Control(label = Strings.Songs.edit(row.name), visible = "✎", onPress = { onEdit(row.song) })
                            Control(label = Strings.Songs.remove(row.name), visible = "✕", onPress = { onDelete(row.song) })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Control(
                                label = Strings.Songs.moveUp(row.name),
                                visible = Strings.Symbol.MOVE_UP,
                                disabled = !canMoveUp(index),
                                onPress = { onMoveUp(row.song) },
                            )
                            Control(
                                label = Strings.Songs.moveDown(row.name),
                                visible = Strings.Symbol.MOVE_DOWN,
                                disabled = !canMoveDown(index, rows.size),
                                onPress = { onMoveDown(row.song) },
                            )
                        }
                    }
                }
            }
        }
    }
}
