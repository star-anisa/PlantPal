package com.dama.plantpal

import com.dama.plantpal.utils.capitalizeEachWord
import com.dama.plantpal.utils.getStringValue
import com.dama.plantpal.utils.sanitizePlantName
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

class UIDataUtilsTest{

    @ParameterizedTest
    @MethodSource("provideCapitalizeCases")
    fun `capitalizeEachWord should format string correctly`(input: String, expected: String) {
        assertEquals(expected, input.capitalizeEachWord())
    }

    @ParameterizedTest
    @MethodSource("provideSanitizeCases")
    fun `sanitizePlantName replaces non-alphanumeric characters`(input: String, expected: String) {
        assertEquals(expected, sanitizePlantName(input))
    }

    @ParameterizedTest
    @MethodSource("provideStringValueCases")
    fun `getStringValue converts value to string correctly`(input: Any?, expected: String) {
        assertEquals(expected, getStringValue(input))
    }

    companion object {
        @JvmStatic
        fun provideCapitalizeCases(): Stream<Arguments> {
            return Stream.of(
                Arguments.of("hello world", "Hello World"),
                Arguments.of("HELLO WORLD", "HELLO WORLD"),
                Arguments.of("tesTInG", "TesTInG"),
                Arguments.of("", ""),
                Arguments.of("123 plant", "123 Plant")
            )
        }

        @JvmStatic
        fun provideSanitizeCases(): Stream<Arguments> {
            return Stream.of(
                Arguments.of("plant-name!", "plant_name_"),
                Arguments.of("green leaf 123", "green_leaf_123"),
                Arguments.of("special#chars", "special_chars"),
                Arguments.of("already_valid", "already_valid")
            )
        }

        @JvmStatic
        fun provideStringValueCases(): Stream<Arguments> {
            return Stream.of(
                Arguments.of("hello", "hello"),
                Arguments.of(listOf("a", "b"), "a, b"),
                Arguments.of(listOf(1, 2), "1, 2"),
                Arguments.of(123, "N/A"),
                Arguments.of(null, "N/A")
            )
        }
    }
}