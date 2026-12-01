// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StickerLookTest {
    @Test fun optionCountsMatchTheDesign() {
        assertEquals(7, StickerBorder.entries.size)
        assertEquals(8, StickerIcon.entries.size)
        assertEquals(8, StickerColor.entries.size)
    }

    @Test fun optionOrderIsFrozen() {
        assertEquals(listOf("square", "dashed", "cloud", "circle", "corners", "spiky", "none"), StickerBorder.entries.map { it.key })
        assertEquals(listOf("square", "star", "circle", "triangle", "x", "heart", "pentagon", "infinity"), StickerIcon.entries.map { it.key })
        assertEquals(listOf("red", "orange", "yellow", "green", "blue", "purple", "black", "pink"), StickerColor.entries.map { it.label })
    }

    @Test fun colorsAreDistinctAndOpaque() {
        assertEquals(8, StickerColor.entries.map { it.argb }.toSet().size)
        assertTrue(StickerColor.entries.all { (it.argb ushr 24) == 0xFF })
    }

    @Test fun databaseDefaultsMatchTheEnums() {
        // The v8 migration hard-codes red (-1754827), 'circle' and 'none'.
        assertEquals(-1754827, StickerColor.RED.argb)
        assertEquals("circle", StickerIcon.CIRCLE.key)
        assertEquals("none", StickerBorder.NONE.key)
        assertEquals(StickerLook(), StickerLook.DEFAULT)
    }

    /** Expected values computed independently with Python's hashlib (SHA-256 of "jpill-sticker-v1:" + id). Must never change. */
    @Test fun suggestionsForKnownIdsAreFrozen() {
        fun look(id: String) = StickerLook.fromTagId(id)
        assertEquals(
            StickerLook(StickerBorder.SPIKY, StickerColor.PURPLE, StickerIcon.CIRCLE, StickerColor.BLACK),
            look("AAAAAAAAAAAAAAAAAAAAAA")
        )
        assertEquals(
            StickerLook(StickerBorder.SPIKY, StickerColor.ORANGE, StickerIcon.INFINITY, StickerColor.BLUE),
            look("0123456789abcdefABCDEF")
        )
        assertEquals(
            StickerLook(StickerBorder.SPIKY, StickerColor.GREEN, StickerIcon.INFINITY, StickerColor.GREEN),
            look("qwertyuiopasdfghjklzxc")
        )
        assertEquals(
            StickerLook(StickerBorder.NONE, StickerColor.BLACK, StickerIcon.INFINITY, StickerColor.PINK),
            look("_-_-_-_-_-_-_-_-_-_-_-")
        )
    }

    @Test fun sameTagAlwaysGivesTheSameLook() {
        val id = NfcTagUriHelper.sampleId(7)
        assertEquals(StickerLook.fromTagId(id), StickerLook.fromTagId(id))
    }

    @Test fun everyOptionIsReachableFromSomeTag() {
        val looks = (0 until 3000).map { StickerLook.fromTagId(NfcTagUriHelper.sampleId(it)) }
        assertEquals(StickerBorder.entries.toSet(), looks.map { it.border }.toSet())
        assertEquals(StickerIcon.entries.toSet(), looks.map { it.icon }.toSet())
        assertEquals(StickerColor.entries.toSet(), looks.map { it.borderColor }.toSet())
        assertEquals(StickerColor.entries.toSet(), looks.map { it.iconColor }.toSet())
        // 3000 tags over 3584 possible looks should give mostly different looks
        assertTrue(looks.toSet().size > 1800)
    }

    @Test fun borderColorIsIgnoredWhenThereIsNoBorder() {
        val a = StickerLook(StickerBorder.NONE, StickerColor.RED, StickerIcon.STAR, StickerColor.BLUE)
        val b = a.copy(borderColor = StickerColor.GREEN)
        assertTrue(a.sameAs(b))
        assertFalse(a.copy(border = StickerBorder.CLOUD).sameAs(b.copy(border = StickerBorder.CLOUD)))
        assertFalse(a.sameAs(a.copy(icon = StickerIcon.HEART)))
        assertFalse(a.sameAs(a.copy(iconColor = StickerColor.PINK)))
        assertFalse(a.sameAs(a.copy(border = StickerBorder.SQUARE)))
    }

    @Test fun descriptionIsSpeakable() {
        assertEquals("red circle", StickerLook.DEFAULT.description)
        assertEquals(
            "yellow heart with a blue spiky border",
            StickerLook(StickerBorder.SPIKY, StickerColor.BLUE, StickerIcon.HEART, StickerColor.YELLOW).description
        )
    }

    @Test fun randomLookIsNeverThePlainRedCircle() {
        val rng = kotlin.random.Random(42)
        repeat(5000) { assertFalse(StickerLook.random(rng = rng).sameAs(StickerLook.DEFAULT)) }
    }

    @Test fun randomLookAvoidsLooksAlreadyTaken() {
        val rng = kotlin.random.Random(7)
        val taken = mutableListOf<StickerLook>()
        repeat(300) {
            val look = StickerLook.random(taken, rng)
            assertTrue("clash with an existing look", taken.none { it.sameAs(look) })
            taken += look
        }
    }

    @Test fun randomLooksVary() {
        val rng = kotlin.random.Random(1)
        val looks = (0 until 200).map { StickerLook.random(rng = rng) }
        assertTrue(looks.toSet().size > 150)
        assertTrue(looks.map { it.border }.toSet().size == StickerBorder.entries.size)
        assertTrue(looks.map { it.icon }.toSet().size == StickerIcon.entries.size)
    }

    @Test fun sameSeedGivesTheSameRandomLook() {
        assertEquals(StickerLook.random(rng = kotlin.random.Random(99)), StickerLook.random(rng = kotlin.random.Random(99)))
    }

    @Test fun descriptionUsesAnBeforeOrange() {
        assertEquals(
            "pink star with an orange corners border",
            StickerLook(StickerBorder.CORNERS, StickerColor.ORANGE, StickerIcon.STAR, StickerColor.PINK).description
        )
    }

    @Test fun storedValuesRoundTripAndUnknownOnesFallBack() {
        val look = StickerLook(StickerBorder.CORNERS, StickerColor.PINK, StickerIcon.PENTAGON, StickerColor.GREEN)
        assertEquals(look, StickerLook.fromStored(look.border.key, look.borderColor.argb, look.icon.key, look.iconColor.argb))
        // an old medicine icon name, a color outside the palette, and nulls
        assertEquals(StickerLook.DEFAULT, StickerLook.fromStored(null, 0x123456, "medication", 0xFF6200EE.toInt()))
        assertEquals(StickerIcon.CIRCLE, StickerIcon.fromKey(null))
        assertEquals(StickerBorder.NONE, StickerBorder.fromKey("wavy"))
    }
}

/** Test-only helper: deterministic pseudo tag ids (not real NFC ids, which are random). */
private object NfcTagUriHelper {
    fun sampleId(n: Int): String = "sample-tag-id-" + n.toString().padStart(8, '0')
}
