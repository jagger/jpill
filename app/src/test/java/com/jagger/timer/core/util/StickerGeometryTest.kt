// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StickerGeometryTest {
    @Test fun everyIconHasShapesInsideTheMiddleOfTheSticker() {
        StickerIcon.entries.forEach { icon ->
            val shapes = StickerGeometry.iconShapes(icon)
            assertTrue("$icon has no shapes", shapes.isNotEmpty())
            val (minX, minY, maxX, maxY) = StickerGeometry.bounds(shapes).toList()
            assertTrue("$icon too big: $minX $minY $maxX $maxY", minX >= 0.15f && minY >= 0.15f && maxX <= 0.85f && maxY <= 0.85f)
            assertTrue("$icon not centred horizontally", Math.abs((minX + maxX) / 2 - 0.5f) < 0.03f)
            assertTrue("$icon not centred vertically", Math.abs((minY + maxY) / 2 - 0.5f) < 0.1f)
            assertTrue("$icon too small", maxX - minX > 0.3f)
        }
    }

    @Test fun filledIconsAreClosedAreas() {
        StickerIcon.entries.filter { !StickerGeometry.iconIsStroked(it) }.forEach { icon ->
            StickerGeometry.iconShapes(icon).forEach { s -> assertTrue("$icon", s.closed && s.points.size >= 3) }
        }
    }

    @Test fun onlyXAndInfinityAreStrokedSymbols() {
        assertEquals(setOf(StickerIcon.X, StickerIcon.INFINITY), StickerIcon.entries.filter { StickerGeometry.iconIsStroked(it) }.toSet())
        assertEquals(2, StickerGeometry.iconShapes(StickerIcon.X).size) // the two strokes
        assertTrue(StickerGeometry.iconShapes(StickerIcon.X).none { it.closed })
    }

    @Test fun everyBorderStaysInsideTheSticker() {
        StickerBorder.entries.filter { it != StickerBorder.NONE }.forEach { border ->
            val shapes = StickerGeometry.borderShapes(border)
            assertTrue("$border has no shapes", shapes.isNotEmpty())
            val (minX, minY, maxX, maxY) = StickerGeometry.bounds(shapes).toList()
            assertTrue("$border out of bounds: $minX $minY $maxX $maxY", minX >= 0.03f && minY >= 0.03f && maxX <= 0.97f && maxY <= 0.97f)
            assertTrue("$border too small", maxX - minX > 0.7f && maxY - minY > 0.7f)
        }
    }

    @Test fun noBorderHasNoShapes() = assertTrue(StickerGeometry.borderShapes(StickerBorder.NONE).isEmpty())

    @Test fun cornersAreFourOpenBrackets() {
        val shapes = StickerGeometry.borderShapes(StickerBorder.CORNERS)
        assertEquals(4, shapes.size)
        assertTrue(shapes.none { it.closed })
        assertTrue(shapes.all { it.points.size == 3 })
    }

    @Test fun framedBordersAreClosedLoops() {
        listOf(StickerBorder.SQUARE, StickerBorder.DASHED, StickerBorder.CLOUD, StickerBorder.CIRCLE, StickerBorder.SPIKY).forEach { b ->
            val s = StickerGeometry.borderShapes(b).single()
            assertTrue("$b", s.closed && s.points.size >= 12)
        }
    }

    @Test fun dashedSharesTheSquareOutline() {
        assertEquals(StickerGeometry.borderShapes(StickerBorder.SQUARE), StickerGeometry.borderShapes(StickerBorder.DASHED))
    }

    @Test fun spikyIsReallySpikyAndCloudIsReallyScalloped() {
        // spiky alternates between an outer and inner ring; cloud has many bumps
        val spiky = StickerGeometry.borderShapes(StickerBorder.SPIKY).single().points
        val radii = spiky.map { Math.hypot((it.x - 0.5f).toDouble(), (it.y - 0.5f).toDouble()) }
        assertTrue(radii.max() - radii.min() > 0.07)
        assertEquals(28, spiky.size)
        assertTrue(StickerGeometry.borderShapes(StickerBorder.CLOUD).single().points.size >= 100)
    }

    @Test fun everyPointIsFinite() {
        (StickerIcon.entries.flatMap { StickerGeometry.iconShapes(it) } + StickerBorder.entries.flatMap { StickerGeometry.borderShapes(it) })
            .flatMap { it.points }.forEach { assertTrue(it.x.isFinite() && it.y.isFinite() && it.x in 0f..1f && it.y in 0f..1f) }
        assertFalse(StickerGeometry.nearlyEqual(0f, 1f))
    }
}
