package com.example.balaghat_app.domain.security

import kotlin.math.hypot

/**
 * Pure validation and 3x3 pattern geometry helpers for PIN, Pattern, and Passcode lock credentials.
 */
object LockCredentialHelper {

    const val MIN_PIN_LENGTH = 4
    const val MIN_PASSCODE_LENGTH = 4
    const val MIN_PATTERN_NODES = 4
    const val PATTERN_GRID_SIZE = 3

    fun isValidPin(pin: String): Boolean =
        pin.length >= MIN_PIN_LENGTH && pin.all { it.isDigit() }

    fun isValidPasscode(passcode: String): Boolean =
        passcode.length >= MIN_PASSCODE_LENGTH

    fun isValidPattern(nodes: List<Int>): Boolean =
        nodes.size >= MIN_PATTERN_NODES &&
            nodes.all { it in 0 until PATTERN_GRID_SIZE * PATTERN_GRID_SIZE } &&
            nodes.distinct().size == nodes.size

    fun encodePattern(nodes: List<Int>): String =
        nodes.joinToString("-")

    /**
     * Appends [nextNode] to [current] if valid and unused, automatically inserting any
     * skipped intermediate collinear node on the 3x3 grid (e.g. 0 -> 2 inserts 1, 2 -> 6 inserts 4).
     */
    fun appendPatternNode(current: List<Int>, nextNode: Int): List<Int> {
        if (nextNode !in 0 until PATTERN_GRID_SIZE * PATTERN_GRID_SIZE) return current
        if (nextNode in current) return current
        val last = current.lastOrNull() ?: return listOf(nextNode)

        val r1 = last / PATTERN_GRID_SIZE
        val c1 = last % PATTERN_GRID_SIZE
        val r2 = nextNode / PATTERN_GRID_SIZE
        val c2 = nextNode % PATTERN_GRID_SIZE

        val updated = current.toMutableList()
        if ((r1 + r2) % 2 == 0 && (c1 + c2) % 2 == 0) {
            val midNode = ((r1 + r2) / 2) * PATTERN_GRID_SIZE + ((c1 + c2) / 2)
            if (midNode != last && midNode != nextNode && midNode !in updated) {
                updated.add(midNode)
            }
        }
        updated.add(nextNode)
        return updated
    }

    /**
     * Computes shortest Euclidean distance from point ([px], [py]) to segment ([x1], [y1])-([x2], [y2]).
     */
    fun distanceToSegment(
        px: Float,
        py: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float
    ): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq <= 0.0001f) {
            return hypot(px - x1, py - y1)
        }
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = x1 + t * dx
        val projY = y1 + t * dy
        return hypot(px - projX, py - projY)
    }
}
