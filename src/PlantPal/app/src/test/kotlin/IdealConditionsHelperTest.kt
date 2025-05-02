import com.dama.plantpal.utils.formatCondition
import com.dama.plantpal.utils.Config
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource

class FormatConditionTest {

    companion object {
        @JvmStatic
        fun testCases() = listOf(
            Arguments.of(Config.UNACHIEVEABLE_DEFAULT_VALUE, 20, "°C", true, "Not Available"),
            Arguments.of(10, Config.UNACHIEVEABLE_DEFAULT_VALUE, "kg", false, "Not Available"),
            Arguments.of(Config.UNACHIEVEABLE_DEFAULT_VALUE, Config.UNACHIEVEABLE_DEFAULT_VALUE, "", true, "Not Available"),

            Arguments.of(5, 15, "m", true, "5m - 15m"),
            Arguments.of(5, 5, "s", true, "5s - 5s"),
            Arguments.of(0, 0, "", true, "0 - 0"),

            Arguments.of(5, 15, "m", false, "5 - 15m"),
            Arguments.of(100, 200, "km", false, "100 - 200km"),
            Arguments.of(-5, 5, "°C", false, "-5 - 5°C"),

            Arguments.of(0, 100, "°F", true, "0°F - 100°F"),
            Arguments.of(-10, -5, "°F", true, "-10°F - -5°F")
        )
    }

    @ParameterizedTest(name = "formatCondition({0}, {1}, {2}, {3}) should return {4}")
    @MethodSource("testCases")
    fun `test formatCondition with various inputs`(
        min: Int,
        max: Int,
        unit: String,
        showUnitOnBoth: Boolean,
        expected: String
    ) {
        val actual = formatCondition(min, max, unit, showUnitOnBoth)
        assertEquals(expected, actual)
    }
}