package com.dama.plantpal

import Config
import android.app.Activity
import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat

class SensorDataHelper(private val activity: Activity) {
    private val humidityText: TextView by lazy { activity.findViewById(R.id.humidityText) }
    private val temperatureText: TextView by lazy { activity.findViewById(R.id.temperatureText) }
    private val waterText: TextView by lazy { activity.findViewById(R.id.waterText) }
    private val lightText: TextView by lazy { activity.findViewById(R.id.lightText) }
    private val humidityBox: CardView by lazy { activity.findViewById(R.id.humidityBox) }
    private val lightBox: CardView by lazy { activity.findViewById(R.id.lightBox) }
    private val temperatureBox: CardView by lazy { activity.findViewById(R.id.temperatureBox) }
    private val waterBox: CardView by lazy { activity.findViewById(R.id.waterBox) }
    private val statusHumidity: TextView by lazy { activity.findViewById(R.id.statusHumidity) }
    private val statusTemperature: TextView by lazy { activity.findViewById(R.id.statusTemperature) }
    private val statusWater: TextView by lazy { activity.findViewById(R.id.statusWater) }
    private val statusLight: TextView by lazy { activity.findViewById(R.id.statusLight) }
    private val idealConditionsCard: ConstraintLayout by lazy { activity.findViewById(R.id.idealConditionsContainer) }
    val fluctuationWarning: TextView by lazy { activity.findViewById(R.id.fluctuationWarning) }

     fun updateSensorDisplay(box: CardView, statusText: TextView, currentValue: Int, min: Int, max: Int): Boolean {
        val isDataUnavailable = (min == Config.UNACHIEVEABLE_DEFAULT_VALUE || max == Config.UNACHIEVEABLE_DEFAULT_VALUE)

        if (isDataUnavailable) {
            box.background = ContextCompat.getDrawable(activity, R.drawable.darkgreen)
            statusText.text = "N/A"
            return false
        }

        val buffer = (max - min).let {
            when {
                it <= 0 -> 0
                it < 10 -> 1
                else -> (it * 0.1).toInt()
            }
        }

         val (backgroundRes, status) = when {
             currentValue < min -> Pair(R.drawable.red, "Low")
             currentValue > max -> Pair(R.drawable.red, "High")
             else -> {
                 val bg = if (currentValue <= min + buffer || currentValue >= max - buffer) {
                     R.drawable.orange
                 } else {
                     R.drawable.green
                 }
                 Pair(bg, "Ideal")
             }
         }

        box.background = ContextCompat.getDrawable(activity, backgroundRes)
        statusText.text = status
        return backgroundRes == R.drawable.orange
    }
    fun updateSensorValuesAndCheckWarnings(
        humidity: Int, minHumidity: Int, maxHumidity: Int,
        temp: Int, minTemp: Int, maxTemp: Int,
        soilMoisture: Int, minSoilMoist: Int, maxSoilMoist: Int,
        light: Int, minLightLux: Int, maxLightLux: Int
    ): Boolean {
        humidityText.text = "$humidity%"
        temperatureText.text = "${temp}°C"
        waterText.text = "$soilMoisture%"
        lightText.text = light.toString()

        val humidityWarning = updateSensorDisplay(humidityBox, statusHumidity, humidity, minHumidity, maxHumidity)
        val tempWarning = updateSensorDisplay(temperatureBox, statusTemperature, temp, minTemp, maxTemp)
        val waterWarning = updateSensorDisplay(waterBox, statusWater, soilMoisture, minSoilMoist, maxSoilMoist)
        val lightWarning = updateSensorDisplay(lightBox, statusLight, light, minLightLux, maxLightLux)

        return humidityWarning || tempWarning || waterWarning || lightWarning
    }

    fun updateWarningLayout(hasWarnings: Boolean) {
        val params = idealConditionsCard.layoutParams as ConstraintLayout.LayoutParams
        val resources = idealConditionsCard.context.resources

        params.topMargin = resources.getDimensionPixelSize(
            if (hasWarnings) R.dimen.margin_orange else R.dimen.margin_default
        )

        idealConditionsCard.layoutParams = params
        fluctuationWarning.visibility = if (hasWarnings) View.VISIBLE else View.GONE
    }

}