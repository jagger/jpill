// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.util

import java.security.MessageDigest

/** Frame drawn around a sticker's symbol. [key] is what the database stores: never rename or reorder. */
enum class StickerBorder(val key: String, val label: String) {
    SQUARE("square", "square"),
    DASHED("dashed", "dashed"),
    CLOUD("cloud", "cloud"),
    CIRCLE("circle", "circle"),
    CORNERS("corners", "corners"),
    SPIKY("spiky", "spiky"),
    NONE("none", "no border");

    companion object { fun fromKey(key: String?): StickerBorder = entries.firstOrNull { it.key == key } ?: NONE }
}

/** Simple symbol in the middle of a sticker. [key] is what the database stores: never rename or reorder. */
enum class StickerIcon(val key: String, val label: String) {
    SQUARE("square", "square"),
    STAR("star", "star"),
    CIRCLE("circle", "circle"),
    TRIANGLE("triangle", "triangle"),
    X("x", "X"),
    HEART("heart", "heart"),
    PENTAGON("pentagon", "pentagon"),
    INFINITY("infinity", "infinity");

    companion object { fun fromKey(key: String?): StickerIcon = entries.firstOrNull { it.key == key } ?: CIRCLE }
}

/** The eight sticker colors. [argb] is what the database stores. Order is part of the tag-id mapping: never reorder. */
enum class StickerColor(val argb: Int, val label: String) {
    RED(0xFFE53935.toInt(), "red"),
    ORANGE(0xFFFB8C00.toInt(), "orange"),
    YELLOW(0xFFFDD835.toInt(), "yellow"),
    GREEN(0xFF43A047.toInt(), "green"),
    BLUE(0xFF1E88E5.toInt(), "blue"),
    PURPLE(0xFF8E24AA.toInt(), "purple"),
    BLACK(0xFF212121.toInt(), "black"),
    PINK(0xFFEC407A.toInt(), "pink");

    companion object { fun fromArgb(argb: Int): StickerColor = entries.firstOrNull { it.argb == argb } ?: RED }
}

/**
 * How a medicine looks: a [border] with its own color around a symbol ([icon]) with its own color. It is meant to be
 * copied onto a physical sticker, so the same tag always suggests the same look ([fromTagId]).
 */
data class StickerLook(
    val border: StickerBorder = StickerBorder.NONE,
    val borderColor: StickerColor = StickerColor.RED,
    val icon: StickerIcon = StickerIcon.CIRCLE,
    val iconColor: StickerColor = StickerColor.RED
) {
    /** Two looks are the same sticker; the border color doesn't matter when there is no border. */
    fun sameAs(other: StickerLook): Boolean =
        icon == other.icon && iconColor == other.iconColor && border == other.border &&
            (border == StickerBorder.NONE || borderColor == other.borderColor)

    /** Spoken description, e.g. "red star with a blue spiky border". */
    val description: String
        get() = "${iconColor.label} ${icon.label}" +
            if (border == StickerBorder.NONE) "" else " with ${article(borderColor.label)} ${borderColor.label} ${border.label} border"

    companion object {
        private fun article(word: String) = if (word.first() in "aeiou") "an" else "a"

        val DEFAULT = StickerLook()
        private const val HASH_PREFIX = "jpill-sticker-v1:"

        /**
         * The look suggested for an NFC tag id. FROZEN: a sticker someone already made from a suggestion must keep
         * matching, so the hash input, the byte positions and the enum orders above must never change. Pinned by tests.
         * Uses SHA-256 so the result is the same on every phone.
         */
        fun fromTagId(tagId: String): StickerLook {
            val h = MessageDigest.getInstance("SHA-256").digest((HASH_PREFIX + tagId).toByteArray(Charsets.UTF_8))
            fun pick(i: Int, n: Int) = (h[i].toInt() and 0xFF) % n
            return StickerLook(
                border = StickerBorder.entries[pick(0, StickerBorder.entries.size)],
                borderColor = StickerColor.entries[pick(1, StickerColor.entries.size)],
                icon = StickerIcon.entries[pick(2, StickerIcon.entries.size)],
                iconColor = StickerColor.entries[pick(3, StickerColor.entries.size)]
            )
        }

        /**
         * A random look for a new medicine: never the plain red circle (it reads as the Japanese flag) and, while there
         * are still free ones, never a look in [taken], so medicines on one phone stay easy to tell apart.
         */
        fun random(taken: Collection<StickerLook> = emptyList(), rng: kotlin.random.Random = kotlin.random.Random): StickerLook {
            var last = DEFAULT
            repeat(500) {
                last = StickerLook(
                    StickerBorder.entries.random(rng), StickerColor.entries.random(rng),
                    StickerIcon.entries.random(rng), StickerColor.entries.random(rng)
                )
                if (!last.sameAs(DEFAULT) && taken.none { it.sameAs(last) }) return last
            }
            return last
        }

        /** From the four values stored on a medicine; anything unknown falls back to the default pieces. */
        fun fromStored(border: String?, borderColor: Int, icon: String?, iconColor: Int) = StickerLook(
            border = StickerBorder.fromKey(border),
            borderColor = StickerColor.fromArgb(borderColor),
            icon = StickerIcon.fromKey(icon),
            iconColor = StickerColor.fromArgb(iconColor)
        )
    }
}
