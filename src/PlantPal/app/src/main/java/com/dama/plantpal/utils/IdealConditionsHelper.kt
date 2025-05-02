package com.dama.plantpal.utils

import android.app.Activity
import android.util.Log
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import com.dama.plantpal.R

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


}