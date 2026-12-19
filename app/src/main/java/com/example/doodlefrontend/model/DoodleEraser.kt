package com.example.doodlefrontend.model

import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object DoodleEraser {
    private const val MIN_PIECE_LENGTH = 0.004f

    fun erase(
        strokes: List<DoodleStroke>,
        from: DoodlePoint,
        to: DoodlePoint,
        radius: Float
    ): List<DoodleStroke> {
        val steps = max(1, ceil(hypot(to.x - from.x, to.y - from.y) / (radius * 0.5f)).toInt())
        return (0..steps).fold(strokes) { remaining, step ->
            eraseAt(remaining, pointBetween(from, to, step / steps.toFloat()), radius)
        }
    }

    private fun eraseAt(
        strokes: List<DoodleStroke>,
        center: DoodlePoint,
        radius: Float
    ): List<DoodleStroke> {
        var changed = false
        val remaining = strokes.flatMap { stroke ->
            val pieces = cut(stroke.points, center, radius + stroke.strokeWidthFraction / 2f)
            if (pieces == null) {
                listOf(stroke)
            } else {
                changed = true
                pieces.map { stroke.copy(points = it) }
            }
        }
        return if (changed) remaining else strokes
    }

    private fun cut(
        points: List<DoodlePoint>,
        center: DoodlePoint,
        radius: Float
    ): List<List<DoodlePoint>>? {
        if (points.size == 1) {
            val distance = hypot(points[0].x - center.x, points[0].y - center.y)
            return if (distance < radius) emptyList() else null
        }

        val pieces = mutableListOf<List<DoodlePoint>>()
        var piece = mutableListOf<DoodlePoint>()
        var wasCut = false

        points.zipWithNext { start, end ->
            val erased = erasedRange(start, end, center, radius)
            if (erased == null) {
                if (piece.isEmpty()) piece.add(start)
                piece.add(end)
            } else {
                wasCut = true
                if (erased.start > 0f) {
                    if (piece.isEmpty()) piece.add(start)
                    piece.add(pointBetween(start, end, erased.start))
                }
                pieces.add(piece)
                piece = mutableListOf()
                if (erased.endInclusive < 1f) {
                    piece.add(pointBetween(start, end, erased.endInclusive))
                    piece.add(end)
                }
            }
        }
        pieces.add(piece)

        return if (wasCut) pieces.filter { lengthOf(it) >= MIN_PIECE_LENGTH } else null
    }

    private fun erasedRange(
        start: DoodlePoint,
        end: DoodlePoint,
        center: DoodlePoint,
        radius: Float
    ): ClosedFloatingPointRange<Float>? {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val fx = start.x - center.x
        val fy = start.y - center.y
        val a = dx * dx + dy * dy
        val c = fx * fx + fy * fy - radius * radius
        if (a == 0f) return if (c < 0f) 0f..1f else null

        val b = 2f * (fx * dx + fy * dy)
        val discriminant = b * b - 4f * a * c
        if (discriminant <= 0f) return null

        val root = sqrt(discriminant)
        val enter = max(0f, (-b - root) / (2f * a))
        val exit = min(1f, (-b + root) / (2f * a))
        return if (enter < exit) enter..exit else null
    }

    private fun pointBetween(start: DoodlePoint, end: DoodlePoint, fraction: Float) = DoodlePoint(
        x = start.x + (end.x - start.x) * fraction,
        y = start.y + (end.y - start.y) * fraction
    )

    private fun lengthOf(points: List<DoodlePoint>): Float =
        points.zipWithNext { a, b -> hypot(b.x - a.x, b.y - a.y) }.sum()
}
