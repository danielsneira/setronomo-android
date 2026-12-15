package com.danielneira.setronomo.ui.metronome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.danielneira.setronomo.domain.Measure
import com.danielneira.setronomo.state.MetronomeState
import com.danielneira.setronomo.ui.components.Control
import com.danielneira.setronomo.ui.strings.Strings

/** The Start/Stop control's spoken name follows the session: stop while running, start otherwise. */
fun startStopLabel(running: Boolean): String =
    if (running) Strings.Metronome.STOP else Strings.Metronome.START

/** The four measures in the order the domain declares them (SPEC §6's check-constraint order). */
fun measureOptions(): List<Measure> = Measure.entries

/**
 * The metronome route (plan §9.2, port of the source's `MetronomeScreen`). Stateless: every value
 * comes from [state] and every press is handed up. The BPM readout is itself the entry point for
 * direct BPM entry ([onEditBpm]); beat dots, the BPM dialog and tap logic arrive in later tasks.
 */
@Composable
fun MetronomeScreen(
    state: MetronomeState,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onSelectMeasure: (Measure) -> Unit,
    onStartStop: () -> Unit,
    onSave: () -> Unit,
    onTap: () -> Unit,
    onEditBpm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Control(
            label = Strings.Metronome.editBpm(state.bpm),
            onPress = onEditBpm,
            visible = state.bpm.toString(),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Control(
                label = Strings.Metronome.DECREASE,
                onPress = onDecrease,
                visible = Strings.Symbol.DECREASE_BPM,
                modifier = Modifier.weight(1f),
            )
            Control(
                label = Strings.Metronome.INCREASE,
                onPress = onIncrease,
                visible = Strings.Symbol.INCREASE_BPM,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            measureOptions().forEach { measure ->
                Control(
                    label = Strings.Format.measure(measure),
                    onPress = { onSelectMeasure(measure) },
                    visible = measure.symbol,
                    selected = measure == state.measure,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Control(
            label = startStopLabel(state.running),
            onPress = onStartStop,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Control(
                label = Strings.Metronome.SAVE,
                onPress = onSave,
                modifier = Modifier.weight(1f),
            )
            Control(
                label = Strings.Metronome.TAP,
                onPress = onTap,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
