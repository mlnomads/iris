package com.example.iris.shared.util

import org.junit.Assert.assertEquals
import org.junit.Test

class VectorMathTest {

    @Test
    fun testCosineSimilarityIdenticalVectors() {
        val v1 = floatArrayOf(1.0f, 0.0f, 0.0f)
        val v2 = floatArrayOf(1.0f, 0.0f, 0.0f)
        assertEquals(1.0f, v1.cosineSimilarity(v2), 1e-5f)
    }

    @Test
    fun testCosineSimilarityOrthogonalVectors() {
        val v1 = floatArrayOf(1.0f, 0.0f, 0.0f)
        val v2 = floatArrayOf(0.0f, 1.0f, 0.0f)
        assertEquals(0.0f, v1.cosineSimilarity(v2), 1e-5f)
    }

    @Test
    fun testCosineSimilarityOppositeVectors() {
        val v1 = floatArrayOf(1.0f, 0.0f, 0.0f)
        val v2 = floatArrayOf(-1.0f, 0.0f, 0.0f)
        assertEquals(-1.0f, v1.cosineSimilarity(v2), 1e-5f)
    }

    @Test
    fun testToMatchPercent() {
        // -1f similarity maps to 0% match
        assertEquals(0, (-1.0f).toMatchPercent())

        // 0f similarity maps to 50% match
        assertEquals(50, 0.0f.toMatchPercent())

        // 1f similarity maps to 100% match
        assertEquals(100, 1.0f.toMatchPercent())

        // 0.5f similarity maps to 75% match
        assertEquals(75, 0.5f.toMatchPercent())
    }
}
