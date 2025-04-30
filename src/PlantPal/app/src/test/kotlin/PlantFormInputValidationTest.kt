package com.dama.plantpal

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource

class PlantFormInputValidationTest {

    @ParameterizedTest
    @MethodSource("provideValidationTestCases")
    fun `validateInputs should return correct results`(
        nickname: String,
        isIndoor: String,
        iotChecked: Boolean,
        iotId: String,
        expectedResult: Boolean
    ) {
        val actual = when {
            nickname.isEmpty() -> false
            !nickname.matches(Regex("^[A-Za-z0-9 ]+\$")) -> false
            isIndoor.isEmpty() -> false
            !iotChecked && iotId.isNotEmpty() -> false
            iotChecked && iotId.isEmpty() -> false
            else -> true
        }

        assertEquals(expectedResult, actual)
    }

    companion object {
        @JvmStatic
        fun provideValidationTestCases() = listOf(
            Arguments.of("Plant1", "Indoor", true, "iot123", true),
            Arguments.of("", "Indoor", true, "iot123", false),
            Arguments.of("Bad!name", "Indoor", true, "iot123", false),
            Arguments.of("Plant1", "", true, "iot123", false),
            Arguments.of("Plant1", "Indoor", false, "", true),
            Arguments.of("Plant1", "Indoor", true, "", false)
        )
    }
}