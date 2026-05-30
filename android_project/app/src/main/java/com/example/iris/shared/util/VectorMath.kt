package com.example.iris.shared.util

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Extension functions for [FloatArray]-based embedding vectors.
 *
 * These utilities assume 512-dimensional CLIP embeddings but work
 * correctly for any dimensionality.
 */

/**
 * Computes the cosine similarity between `this` vector and [other].
 *
 * For L2-normalised (unit) vectors, this is equivalent to the dot product.
 * For non-normalised vectors, full cosine similarity is computed.
 *
 * @return a value in [-1, 1] where 1 = identical direction,
 *         0 = orthogonal, -1 = opposite direction.
 * @throws IllegalArgumentException if the arrays have different sizes.
 */
fun FloatArray.cosineSimilarity(other: FloatArray): Float {
    require(size == other.size) {
        "Vector dimensions must match: $size vs ${other.size}"
    }
    if (isEmpty()) return 0f

    var dot = 0.0
    var normA = 0.0
    var normB = 0.0
    for (i in indices) {
        val a = this[i].toDouble()
        val b = other[i].toDouble()
        dot += a * b
        normA += a * a
        normB += b * b
    }

    val denominator = sqrt(normA) * sqrt(normB)
    if (denominator == 0.0) return 0f

    return (dot / denominator).toFloat().coerceIn(-1f, 1f)
}

/**
 * Converts a cosine similarity score in [-1, 1] into a human-readable
 * match percentage in [0, 100].
 *
 * Mapping: -1 → 0 %, 0 → 50 %, 1 → 100 %.
 *
 * Intended to be called on a *scalar* similarity result, but for
 * convenience we accept a [FloatArray] with a single element too.
 */
fun Float.toMatchPercent(): Int {
    return ((this + 1f) / 2f * 100f)
        .roundToInt()
        .coerceIn(0, 100)
}

/**
 * Formats this vector for debug logging.
 *
 * @param precision number of decimal places to display.
 * @return e.g. `"[0.1234, -0.5678, …] (dim=512)"`
 */
fun FloatArray.toVectorString(precision: Int = 4): String {
    if (isEmpty()) return "[empty] (dim=0)"
    val maxDisplay = 6
    val fmt = "%.${precision}f"
    val elements = take(maxDisplay).joinToString(", ") { fmt.format(it) }
    val suffix = if (size > maxDisplay) ", …" else ""
    return "[$elements$suffix] (dim=$size)"
}

/**
 * Checks whether this vector is approximately a unit vector
 * (i.e. ‖v‖₂ ≈ 1).
 *
 * @param tolerance acceptable deviation from 1.0
 * @return `true` when `|‖v‖₂ - 1| <= tolerance`
 */
fun FloatArray.isUnitVector(tolerance: Float = 0.01f): Boolean {
    if (isEmpty()) return false
    var sumSq = 0.0
    for (v in this) sumSq += v.toDouble() * v.toDouble()
    val norm = sqrt(sumSq).toFloat()
    return abs(norm - 1f) <= tolerance
}
