package com.amylens.mobile.m1.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageValidatorTest {

    @Test
    fun `dark image returns confidence 0 and TOO_DARK error`() {
        val darkPixels = IntArray(100 * 100) { 0xFF000000.toInt() } // pure black
        val result = ImageValidator.validate(darkPixels, 100, 100)
        assertEquals(0.0, result.confidence, 0.0)
        assertTrue(result.errors.contains("TOO_DARK"))
    }

    @Test
    fun `bright image returns confidence 0 and TOO_BRIGHT error`() {
        val brightPixels = IntArray(100 * 100) { 0xFFFFFFFF.toInt() } // pure white
        val result = ImageValidator.validate(brightPixels, 100, 100)
        assertEquals(0.0, result.confidence, 0.0)
        assertTrue(result.errors.contains("TOO_BRIGHT"))
    }

    @Test
    fun `blurry image returns confidence 0 and BLURRY error`() {
        val uniformPixels = IntArray(100 * 100) { 0xFF808080.toInt() } // flat grey
        val result = ImageValidator.validate(uniformPixels, 100, 100)
        assertEquals(0.0, result.confidence, 0.0)
        assertTrue(result.errors.contains("BLURRY"))
    }
}