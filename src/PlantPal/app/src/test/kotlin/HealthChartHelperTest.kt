package com.dama.plantpal

import com.dama.plantpal.utils.daysBetween
import com.dama.plantpal.utils.formatHealthDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.text.SimpleDateFormat
import java.util.*
import java.util.stream.Stream

class HealthChartUtilsTest {

    @ParameterizedTest
    @MethodSource("provideDaysBetweenCases")
    fun `daysBetween calculates correct day difference`(date1: Date, date2: Date, expectedDays: Int) {
        assertEquals(expectedDays, daysBetween(date1, date2))
    }

    @ParameterizedTest
    @MethodSource("provideFormatHealthDateCases")
    fun `formatHealthDate formats timestamp correctly`(timestamp: String?, expected: String) {
        val result = formatHealthDate(timestamp)
        assertEquals(expected, result)
    }


    companion object {
        private val sdf = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.US)

        @JvmStatic
        fun provideDaysBetweenCases(): Stream<Arguments> {
            val date1 = sdf.parse("01-01-2023 00:00:00")!!
            val date2 = sdf.parse("02-01-2023 00:00:00")!!
            val date3 = sdf.parse("01-01-2023 12:00:00")!!

            return Stream.of(
                Arguments.of(date1, date1, 0),
                Arguments.of(date1, date2, 1),
                Arguments.of(date1, date3, 0)
            )
        }

        @JvmStatic
        fun provideFormatHealthDateCases(): Stream<Arguments> {
            return Stream.of(
                Arguments.of("10-05-2023 14:30:00", "May 10, 14:30"),
                Arguments.of("invalid-date", "--"),
                Arguments.of(null, "Not available"),
                Arguments.of("31-02-2023 00:00:00", "--")
            )
        }
    }
}