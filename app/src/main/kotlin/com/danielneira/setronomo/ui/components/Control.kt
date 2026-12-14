package com.danielneira.setronomo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielneira.setronomo.ui.ink.Ink

/** A finger needs 44 dp: the floor of every control, symbol or word (port of `Control.tsx`). */
const val CONTROL_MIN_DP: Int = 44

/**
 * What the button paints: [visible] when a symbol is given, otherwise the [label] itself. The
 * visible text is also the accessible name (D6) unless a symbol paints and leaves the sentence
 * to the screen reader.
 */
fun controlPainted(label: String, visible: String?): String = visible ?: label

/**
 * One pressable control: an optional painted symbol, a spoken [label] and the 44 dp floor.
 * [selected] is a fill and a heavier label, not only a border tint.
 */
@Composable
fun Control(
    label: String,
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
    visible: String? = null,
    disabled: Boolean = false,
    selected: Boolean = false,
) {
    val shape = RoundedCornerShape(6.dp)
    val borderColor = if (selected) Color(0xFF3D3D3D) else Ink.muted
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = CONTROL_MIN_DP.dp, minWidth = CONTROL_MIN_DP.dp)
            .then(if (selected) Modifier.background(Color(0xFFD6D6D6), shape) else Modifier)
            .border(BorderStroke(1.dp, borderColor), shape)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
                this.selected = selected
                if (disabled) this.disabled()
            }
            .clickable(enabled = !disabled, role = Role.Button, onClick = onPress)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = controlPainted(label, visible),
            fontSize = if (visible == null) 16.sp else 24.sp,
            lineHeight = if (visible == null) 20.sp else 28.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}
