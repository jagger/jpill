// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.util

/** Units a medication can be given. How a medicine looks (border, symbol, colors) is in [StickerLook]. */
object PillAppearance {
    val units: List<String> = listOf("mg", "ml", "pill", "IU", "mcg", "other")

    /**
     * Units shown in the dropdown: the presets plus [current] when it is something else
     * (catalog picks and strength chips can set units like "g" or "%"), so it still displays.
     */
    fun unitOptions(current: String): List<String> =
        if (current.isBlank() || current in units) units else units.dropLast(1) + current + units.last()
}
