// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * A button that only fires after being held down for [holdMillis], so a double tap or a stray touch can't log a
 * repeat dose. A fill sweeps across while held; letting go early cancels. TalkBack users get a custom action
 * instead, since holding is awkward with a screen reader.
 */
@Composable
fun HoldToConfirmButton(
    label: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    holdMillis: Int = 3000
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(20.dp)
    val fill = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .drawBehind {
                drawRect(fill, size = Size(size.width * progress.value, size.height))
            }
            .semantics {
                role = Role.Button
                customActions = listOf(CustomAccessibilityAction("Confirm: $label") { onConfirmed(); true })
            }
            .pointerInput(holdMillis) {
                detectTapGestures(
                    onPress = {
                        val job = scope.launch {
                            progress.snapTo(0f)
                            progress.animateTo(1f, tween(holdMillis, easing = LinearEasing))
                            onConfirmed()
                            progress.snapTo(0f)
                        }
                        tryAwaitRelease()
                        // A release before the fill completes cancels the pending confirm.
                        job.cancel()
                        scope.launch { progress.snapTo(0f) }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            if (progress.value > 0f) "Keep holding…" else "Hold to: $label",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}
