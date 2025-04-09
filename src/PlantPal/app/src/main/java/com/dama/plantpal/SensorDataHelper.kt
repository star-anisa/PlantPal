package com.dama.plantpal

import Config
import android.app.Activity
import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat

class SensorDataHelper(private val context: Context) {
    private val humidityText: TextView by lazy { (context as Activity).findViewById(R.id.humidityText) }
    private val temperatureText: TextView by lazy { (context as Activity).findViewById(R.id.temperatureText) }
    private val waterText: TextView by lazy { (context as Activity).findViewById(R.id.waterText) }
    private val lightText: TextView by lazy { (context as Activity).findViewById(R.id.lightText) }
    private val humidityBox: CardView by lazy { (context as Activity).findViewById(R.id.humidityBox) }
    private val lightBox: CardView by lazy { (context as Activity).findViewById(R.id.lightBox) }
    private val temperatureBox: CardView by lazy { (context as Activity).findViewById(R.id.temperatureBox) }
    private val waterBox: CardView by lazy { (context as Activity).findViewById(R.id.waterBox) }
    private val statusHumidity: TextView by lazy { (context as Activity).findViewById(R.id.statusHumidity) }
    private val statusTemperature: TextView by lazy { (context as Activity).findViewById(R.id.statusTemperature) }
    private val statusWater: TextView by lazy { (context as Activity).findViewById(R.id.statusWater) }
    private val statusLight: TextView by lazy { (context as Activity).findViewById(R.id.statusLight) }
    private val idealConditionsCard: ConstraintLayout by lazy { (context as Activity).findViewById(R.id.idealConditionsContainer) }
    private val fluctuationWarning: TextView by lazy { (context as Activity).findViewById(R.id.fluctuationWarning) }

     fun updateSensorDisplay(box: CardView, statusText: TextView, currentValue: Int, min: Int, max: Int): Boolean {
        val isDataUnavailable = (min == Config.UNACHIEVEABLE_DEFAULT_VALUE || max == Config.UNACHIEVEABLE_DEFAULT_VALUE)

        if (isDataUnavailable) {
            box.background = ContextCompat.getDrawable(context, R.drawable.darkgreen)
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
            currentValue <= min + buffer || currentValue >= max - buffer ->
                Pair(R.drawable.orange, if (currentValue <= min + buffer) "Low" else "High")
            else -> Pair(R.drawable.green, "Ideal")
        }

        box.background = ContextCompat.getDrawable(context, backgroundRes)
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