// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.add_pill.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jagger.timer.core.util.StickerBorder
import com.jagger.timer.core.util.StickerColor
import com.jagger.timer.core.util.StickerIcon
import com.jagger.timer.core.util.StickerLook
import com.jagger.timer.ui.sticker.StickerView

/** Pick a medicine's sticker look: border, border color, symbol, symbol color, with a live preview. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun LookPicker(
    look: StickerLook,
    onBorder: (StickerBorder) -> Unit,
    onBorderColor: (StickerColor) -> Unit,
    onIcon: (StickerIcon) -> Unit,
    onIconColor: (StickerColor) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StickerView(look, 72.dp)
            Text(
                "How this medicine looks in your lists. You can make a matching sticker for its tag.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text("Border", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StickerBorder.entries.forEach { b ->
                OptionTile(selected = look.border == b, description = b.label, onClick = { onBorder(b) }) {
                    StickerView(look.copy(border = b), 40.dp, describe = false)
                }
            }
        }
        if (look.border != StickerBorder.NONE) {
            Text("Border color", style = MaterialTheme.typography.labelMedium)
            ColorRow(selected = look.borderColor, what = "border", onPick = onBorderColor)
        }
        Text("Symbol", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StickerIcon.entries.forEach { i ->
                OptionTile(selected = look.icon == i, description = i.label, onClick = { onIcon(i) }) {
                    StickerView(look.copy(border = StickerBorder.NONE, icon = i), 40.dp, describe = false)
                }
            }
        }
        Text("Symbol color", style = MaterialTheme.typography.labelMedium)
        ColorRow(selected = look.iconColor, what = "symbol", onPick = onIconColor)
    }
}

@Composable
private fun OptionTile(selected: Boolean, description: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize() // 48dp touch target
            .size(48.dp)
            .border(
                if (selected) 3.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(10.dp)
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) { content() }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ColorRow(selected: StickerColor, what: String, onPick: (StickerColor) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StickerColor.entries.forEach { c ->
            val color = Color(c.argb)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .background(color, CircleShape)
                    .border(
                        if (c == selected) 3.dp else 1.dp,
                        if (c == selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape
                    )
                    .selectable(selected = c == selected, role = Role.RadioButton, onClick = { onPick(c) })
                    .semantics { contentDescription = "${c.label} $what color" },
                contentAlignment = Alignment.Center
            ) {
                if (c == selected) Icon(
                    Icons.Default.Check, contentDescription = null,
                    tint = if (color.luminance() > 0.5f) Color.Black else Color.White, modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * The look worked out from an NFC tag's id. The same tag always gives the same look, so a sticker made from it keeps
 * matching, even on another phone. [lookOwner] names another medicine that already has this exact look.
 */
@Composable
fun StickerSuggestion(
    tagId: String,
    current: StickerLook,
    lookOwner: suspend (StickerLook) -> String?,
    onUse: (StickerLook) -> Unit
) {
    val suggested = remember(tagId) { StickerLook.fromTagId(tagId) }
    val owner by produceState<String?>(null, suggested) { value = lookOwner(suggested) }
    val inUse = current.sameAs(suggested)
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            StickerView(suggested, 88.dp)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Suggested sticker", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${suggested.description.replaceFirstChar { it.uppercase() }}. Worked out from this tag's id, so it " +
                        "stays the same. Make a sticker like it and stick it on the tag.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                owner?.let {
                    Text("Another medicine, $it, already uses this exact look.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (inUse) Text("This is the look in use now.", style = MaterialTheme.typography.labelMedium)
                else OutlinedButton(onClick = { onUse(suggested) }, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) { Text("Use this look") }
            }
        }
    }
}
