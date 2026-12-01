// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.ui.sticker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.jagger.timer.core.util.Shape
import com.jagger.timer.core.util.StickerBorder
import com.jagger.timer.core.util.StickerGeometry
import com.jagger.timer.core.util.StickerLook

/**
 * A medicine's sticker look: a colored symbol inside a colored border, drawn on a white "paper" square so every color
 * stays readable on light and dark themes (and it looks like the real sticker it is meant to be copied onto).
 * Set [describe] false when the surrounding row already says the same thing to a screen reader.
 */
@Composable
fun StickerView(look: StickerLook, size: Dp, modifier: Modifier = Modifier, paper: Boolean = true, describe: Boolean = true) {
    val semantics = if (describe) Modifier.semantics { contentDescription = look.description } else Modifier.clearAndSetSemantics { }
    Canvas(modifier.size(size).then(semantics)) { drawSticker(look, this.size.minDimension, paper) }
}

fun DrawScope.drawSticker(look: StickerLook, s: Float, paper: Boolean) {
    if (paper) {
        drawRoundRect(Color.White, cornerRadius = CornerRadius(s * 0.16f))
        drawRoundRect(Color(0x26000000), cornerRadius = CornerRadius(s * 0.16f), style = Stroke(width = (s * 0.02f).coerceAtLeast(1f)))
    }
    val borderWidth = s * 0.055f
    val borderStyle = Stroke(
        width = borderWidth, cap = StrokeCap.Round, join = StrokeJoin.Round,
        pathEffect = if (look.border == StickerBorder.DASHED) PathEffect.dashPathEffect(floatArrayOf(borderWidth * 2.4f, borderWidth * 1.9f)) else null
    )
    StickerGeometry.borderShapes(look.border).forEach { drawPath(it.toPath(s), Color(look.borderColor.argb), style = borderStyle) }

    val stroked = StickerGeometry.iconIsStroked(look.icon)
    val iconStyle = if (stroked) Stroke(width = s * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round) else Fill
    StickerGeometry.iconShapes(look.icon).forEach { drawPath(it.toPath(s), Color(look.iconColor.argb), style = iconStyle) }
}

private fun Shape.toPath(s: Float): Path = Path().apply {
    points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x * s, p.y * s) else lineTo(p.x * s, p.y * s) }
    if (closed) close()
}
