// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.util

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A point in sticker space: the sticker is the unit square, centre (0.5, 0.5), y pointing down. */
data class Pt(val x: Float, val y: Float)

/** One outline or filled area as a polyline. Kept free of Android types so it is unit-tested; the UI turns it into a Path. */
data class Shape(val points: List<Pt>, val closed: Boolean)

/** Shapes for the sticker parts. The border lives in radius ~0.46 of the centre, the symbol inside ~0.30. */
object StickerGeometry {
    private const val C = 0.5f

    /** Symbols drawn as a thick line instead of a filled area. */
    fun iconIsStroked(icon: StickerIcon): Boolean = icon == StickerIcon.X || icon == StickerIcon.INFINITY

    fun iconShapes(icon: StickerIcon): List<Shape> = when (icon) {
        StickerIcon.SQUARE -> listOf(Shape(roundedRect(0.27f, 0.27f, 0.73f, 0.73f, 0.04f), true))
        StickerIcon.STAR -> listOf(Shape(star(5, 0.31f, 0.125f), true))
        StickerIcon.CIRCLE -> listOf(Shape(circle(0.26f), true))
        StickerIcon.TRIANGLE -> listOf(Shape(polygon(3, 0.31f), true))
        StickerIcon.X -> listOf(
            Shape(listOf(Pt(0.32f, 0.32f), Pt(0.68f, 0.68f)), false),
            Shape(listOf(Pt(0.68f, 0.32f), Pt(0.32f, 0.68f)), false)
        )
        StickerIcon.HEART -> listOf(Shape(heart(0.28f), true))
        StickerIcon.PENTAGON -> listOf(Shape(polygon(5, 0.29f), true))
        StickerIcon.INFINITY -> listOf(Shape(infinity(0.32f), true))
    }

    fun borderShapes(border: StickerBorder): List<Shape> = when (border) {
        StickerBorder.SQUARE, StickerBorder.DASHED -> listOf(Shape(roundedRect(0.07f, 0.07f, 0.93f, 0.93f, 0.12f), true))
        StickerBorder.CIRCLE -> listOf(Shape(circle(0.43f), true))
        StickerBorder.CLOUD -> listOf(Shape(cloud(10, 0.35f), true))
        StickerBorder.SPIKY -> listOf(Shape(star(14, 0.46f, 0.37f), true))
        StickerBorder.CORNERS -> corners(0.09f, 0.26f)
        StickerBorder.NONE -> emptyList()
    }

    private fun circle(r: Float, n: Int = 72) = (0 until n).map { i ->
        val a = 2 * PI * i / n
        Pt((C + r * cos(a)).toFloat(), (C + r * sin(a)).toFloat())
    }

    /** Regular polygon with a vertex pointing up. */
    private fun polygon(sides: Int, r: Float) = (0 until sides).map { i ->
        val a = -PI / 2 + 2 * PI * i / sides
        Pt((C + r * cos(a)).toFloat(), (C + r * sin(a)).toFloat())
    }

    /** Star / starburst with [points] tips alternating between [outer] and [inner] radius, one tip pointing up. */
    private fun star(points: Int, outer: Float, inner: Float) = (0 until points * 2).map { i ->
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + PI * i / points
        Pt((C + r * cos(a)).toFloat(), (C + r * sin(a)).toFloat())
    }

    private fun roundedRect(l: Float, t: Float, r: Float, b: Float, rad: Float, seg: Int = 8): List<Pt> {
        val out = ArrayList<Pt>()
        fun arc(cx: Float, cy: Float, from: Double) {
            for (i in 0..seg) {
                val a = from + (PI / 2) * i / seg
                out += Pt((cx + rad * cos(a)).toFloat(), (cy + rad * sin(a)).toFloat())
            }
        }
        arc(r - rad, t + rad, -PI / 2)   // top right
        arc(r - rad, b - rad, 0.0)       // bottom right
        arc(l + rad, b - rad, PI / 2)    // bottom left
        arc(l + rad, t + rad, PI)        // top left
        return out
    }

    /** Scalloped outline: a ring of [bumps] half-circles bulging outward. */
    private fun cloud(bumps: Int, ringRadius: Float, seg: Int = 10): List<Pt> {
        val out = ArrayList<Pt>()
        for (i in 0 until bumps) {
            val a0 = 2 * PI * i / bumps
            val a1 = 2 * PI * (i + 1) / bumps
            val ax = C + ringRadius * cos(a0); val ay = C + ringRadius * sin(a0)
            val bx = C + ringRadius * cos(a1); val by = C + ringRadius * sin(a1)
            val mx = (ax + bx) / 2; val my = (ay + by) / 2
            val chord = sqrt(((bx - ax) * (bx - ax) + (by - ay) * (by - ay)).toDouble())
            val r = chord / 2
            val vx = (bx - ax) / chord; val vy = (by - ay) / chord                     // along the chord
            val ulen = sqrt(((mx - C) * (mx - C) + (my - C) * (my - C)).toDouble())
            val ux = (mx - C) / ulen; val uy = (my - C) / ulen                          // outward
            for (s in 0 until seg) {
                val phi = PI * s / seg
                out += Pt((mx - r * cos(phi) * vx + r * sin(phi) * ux).toFloat(), (my - r * cos(phi) * vy + r * sin(phi) * uy).toFloat())
            }
        }
        return out
    }

    private fun corners(inset: Float, arm: Float): List<Shape> {
        val lo = inset; val hi = 1f - inset
        return listOf(
            Shape(listOf(Pt(lo, lo + arm), Pt(lo, lo), Pt(lo + arm, lo)), false),
            Shape(listOf(Pt(hi - arm, lo), Pt(hi, lo), Pt(hi, lo + arm)), false),
            Shape(listOf(Pt(hi, hi - arm), Pt(hi, hi), Pt(hi - arm, hi)), false),
            Shape(listOf(Pt(lo + arm, hi), Pt(lo, hi), Pt(lo, hi - arm)), false)
        )
    }

    /** The classic heart curve, scaled so its widest/tallest extent is about 2 x [half]. */
    private fun heart(half: Float, n: Int = 72): List<Pt> {
        val raw = (0 until n).map { i ->
            val t = 2 * PI * i / n
            val x = 16 * sin(t).let { it * it * it }
            val y = 13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t)
            x to -y // flip: sticker y points down
        }
        val minY = raw.minOf { it.second }; val maxY = raw.maxOf { it.second }
        val s = half * 2 / 32.0
        val cy = (minY + maxY) / 2
        return raw.map { (x, y) -> Pt((C + x * s).toFloat(), (C + (y - cy) * s).toFloat()) }
    }

    /** Lemniscate of Bernoulli (the sideways 8), [half] wide on each side of the centre. */
    private fun infinity(half: Float, n: Int = 96): List<Pt> = (0 until n).map { i ->
        val t = 2 * PI * i / n
        val d = 1 + sin(t) * sin(t)
        Pt((C + half * cos(t) / d).toFloat(), (C + half * sin(t) * cos(t) / d).toFloat())
    }

    /** Bounding box of a shape list, for tests and layout. */
    fun bounds(shapes: List<Shape>): FloatArray {
        val pts = shapes.flatMap { it.points }
        return floatArrayOf(pts.minOf { it.x }, pts.minOf { it.y }, pts.maxOf { it.x }, pts.maxOf { it.y })
    }

    internal fun nearlyEqual(a: Float, b: Float, eps: Float = 1e-3f) = abs(a - b) <= eps
}
