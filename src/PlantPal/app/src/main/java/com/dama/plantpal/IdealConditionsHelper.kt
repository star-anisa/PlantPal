// IdealConditionsHelper.kt
package com.dama.plantpal

import android.app.Activity
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView

class IdealConditionsHelper(private val activity: Activity) {
    private val arrowIcon: ImageView by lazy { activity.findViewById(R.id.arrowIcon) }
    private val expandableCard: CardView by lazy { activity.findViewById(R.id.expandableCard) }
    private val idealHumidity: TextView by lazy { activity.findViewById(R.id.idealHumidity) }
    private val idealTemp: TextView by lazy { activity.findViewById(R.id.idealTemp) }
    private val idealSoilMoisture: TextView by lazy { activity.findViewById(R.id.idealSoilMoisture) }
    private val idealLight: TextView by lazy { activity.findViewById(R.id.idealLight) }

    private val headerLayout: LinearLayout = activity.findViewById<LinearLayout>(R.id.headerLayout).apply {
        setOnClickListener {
            Log.d("IdealConditions", "Header clicked!")
            toggleExpandable(expandableCard, arrowIcon)
        }
    }

    fun updateConditions(
        minEnvHumid: Int,
        maxEnvHumid: Int,
        minTemp: Int,
        maxTemp: Int,
        minSoilMoist: Int,
        maxSoilMoist: Int,
        minLightLux: Int,
        maxLightLux: Int
    ) {
        idealHumidity.text = formatCondition(minEnvHumid, maxEnvHumid, "%")
        idealTemp.text = formatCondition(minTemp, maxTemp, "°C")
        idealSoilMoisture.text = formatCondition(minSoilMoist, maxSoilMoist, "%")
        idealLight.text = formatCondition(minLightLux, maxLightLux, "lux", false)
    }

    private fun formatCondition(
        min: Int,
        max: Int,
        unit: String,
        showUnitOnBoth: Boolean = true
    ): String {
        return if (min == Config.UNACHIEVEABLE_DEFAULT_VALUE || max == Config.UNACHIEVEABLE_DEFAULT_VALUE) {
            "Not Available"
        } else {
            val minPart = if (showUnitOnBoth) "$min$unit" else "$min"
            "$minPart - $max$unit"
        }
    }

}