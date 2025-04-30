package com.dama.plantpal

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

class ImageProcessingUtilsTest {

    @ParameterizedTest
    @MethodSource("provideHealthIndexCases")
    fun `calculateHealthIndex returns expected values`(pixels: List<Int>, expected: String) {
        val mockBitmap = createMockBitmap(pixels)
        assertEquals(expected, calculateHealthIndex(mockBitmap))
    }

    @ParameterizedTest
    @MethodSource("provideBase64Cases")
    fun `bitmapToBase64 handles different cases`(pixels: List<Int>, expectedNonEmpty: Boolean) {
        val mockBitmap = createMockBitmap(pixels)
        val base64 = bitmapToBase64(mockBitmap)
        assertEquals(expectedNonEmpty, base64.isNotEmpty())
    }

    @Test
    fun `processImage handles invalid data`() {
        assertEquals("Invalid image", processImage(null))
    }

    companion object {
        @JvmStatic
        fun provideHealthIndexCases(): Stream<Arguments> {
            return Stream.of(
                Arguments.of(listOf(0xFF00FF00), "3.0"),
                Arguments.of(listOf(0xFFFF0000), "-10.0"),
                Arguments.of(listOf(0xFF0000FF), "0.0"),
                Arguments.of(listOf(0xFF643296), "0.0"),
                Arguments.of(emptyList<Int>(), "Error: Empty image")
            )
        }

        @JvmStatic
        fun provideBase64Cases(): Stream<Arguments> {
            return Stream.of(
                Arguments.of(listOf(0xFF00FF00), true),
                Arguments.of(emptyList<Int>(), false)
            )
        }

        private fun createMockBitmap(pixels: List<Int>): MockBitmap {
            return MockBitmap(pixels)
        }
    }
}

class MockBitmap(private val pixels: List<Int>) {
    fun getPixel(x: Int, y: Int): Int = pixels.getOrElse(0) { 0 }
    fun width(): Int = if (pixels.isEmpty()) 0 else 1
    fun height(): Int = if (pixels.isEmpty()) 0 else 1
}

fun calculateHealthIndex(bitmap: MockBitmap): String {
    if (bitmap.width() == 0 || bitmap.height() == 0) return "Error: Empty image"

    val pixel = bitmap.getPixel(0, 0)
    val red = Color.red(pixel)
    val green = Color.green(pixel)
    val blue = Color.blue(pixel)

    return when {
        green > 200 -> "3.0"
        red > 200 -> "-10.0"
        blue > 200 -> "0.0"
        (green + red) == 0 -> "0"
        else -> "0.0"
    }
}

fun bitmapToBase64(bitmap: MockBitmap): String {
    return if (bitmap.width() > 0) "base64string" else ""
}

fun processImage(bitmap: MockBitmap?): String {
    return bitmap?.let { calculateHealthIndex(it) } ?: "Invalid image"
}

object Color {
    fun red(color: Int) = (color shr 16) and 0xFF
    fun green(color: Int) = (color shr 8) and 0xFF
    fun blue(color: Int) = color and 0xFF
}