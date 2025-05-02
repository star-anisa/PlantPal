package com.dama.plantpal.utils

import com.dama.plantpal.utils.Config

fun formatCondition(
    min: Int,
    max: Int,
    unit: String,
    showUnitOnBoth: Boolean = true,
    unachievableValue: Int = Config.UNACHIEVEABLE_DEFAULT_VALUE
): String {
    return if (min == unachievableValue || max == unachievableValue) {
        "Not Available"
    } else {
        val minPart = if (showUnitOnBoth) "$min$unit" else "$min"
        "$minPart - $max$unit"
    }
}