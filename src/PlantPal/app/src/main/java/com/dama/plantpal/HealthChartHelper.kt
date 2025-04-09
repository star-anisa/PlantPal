import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.dama.plantpal.CameraActivity
import com.dama.plantpal.CustomMarkerView
import com.dama.plantpal.R
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.AxisBase
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.LegendEntry
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IAxisValueFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class HealthChartHelper(private val context: Context) {
    private val diseaseStatusText: TextView by lazy {
        (context as Activity).findViewById(R.id.diseaseStatusText)
    }
    private val healthChart: LineChart by lazy {
        (context as Activity).findViewById(R.id.healthChart)
    }

    fun setDiseaseStatus(healthValue: Float?) {
        val (status, color) = when {
            healthValue == null -> Pair("Status: Not available", R.color.gray)
            healthValue < 1f -> Pair("Unhealthy", R.color.del)
            healthValue in 1f..1.5f -> Pair("Stressed", R.color.orange)
            else -> Pair("Healthy", R.color.darkG)
        }

        diseaseStatusText.text = status
        diseaseStatusText.setTextColor(ContextCompat.getColor(context, color))
    }

    fun daysBetween(date1: Date, date2: Date): Int {
        val diff = date2.time - date1.time
        return TimeUnit.MILLISECONDS.toDays(diff).toInt()
    }

    fun displayHealthChart(data: Map<String, Any>, selectedDuration: Int) {
        val entries = mutableListOf<Entry>()
        val labels = mutableListOf<String>()
        val dateFormat = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault())

        val sortedData = data.entries.mapNotNull {
            try {
                val date = dateFormat.parse(it.key) ?: return@mapNotNull null
                Pair(date, it.value.toString().toFloat())
            } catch (e: Exception) {
                Log.e("Chart", "Error parsing date: ${it.key}", e)
                null
            }
        }.sortedBy { it.first }

        if (sortedData.isEmpty()) return

        val startDate = sortedData.first().first

        val filteredData = sortedData
            .groupBy { pair ->
                val daysBetween = daysBetween(startDate, pair.first)
                daysBetween / selectedDuration
            }
            .values
            .mapNotNull { group ->
                group.maxByOrNull { it.first }
            }
            .sortedBy { it.first }

        filteredData.forEachIndexed { index, pair ->
            val clampedValue = if (pair.second <= 0 || pair.second < 0.01f) 0.0f else pair.second

            entries.add(Entry(index.toFloat(), clampedValue))
            labels.add(SimpleDateFormat("dd MMM", Locale.getDefault()).format(pair.first))

        }

        val redColor = ContextCompat.getColor(context, R.color.del)
        val orangeColor = ContextCompat.getColor(context, R.color.orange)
        val greenColor = ContextCompat.getColor(context, R.color.darkG)

        val colors = filteredData.map { (_, value) ->
            when {
                value < 1f -> redColor
                value in 1f..1.5f -> orangeColor
                else -> greenColor
            }
        }

        val dataSet = LineDataSet(entries, "Health Index").apply {
            color = Color.DKGRAY
            lineWidth = 2f
            setDrawCircles(true)
            setCircleColors(colors)
            valueTextColor = Color.BLACK
            setDrawCircleHole(false)
            valueTextSize = 12f
            mode = LineDataSet.Mode.CUBIC_BEZIER
            circleRadius = 5f
        }


        healthChart.apply {
            this.data = LineData(dataSet)

            xAxis.apply {
                valueFormatter = object : IAxisValueFormatter {
                    override fun getFormattedValue(value: Float, axis: AxisBase?): String {
                        return labels.getOrNull(value.toInt()) ?: ""
                    }
                }
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                setDrawGridLines(false)
                labelRotationAngle = 45f
                axisLineColor = Color.DKGRAY
                textColor = Color.BLACK
                typeface = Typeface.SANS_SERIF
            }

            axisLeft.apply {
                granularity = 1.0f
                axisMinimum = 0f
                axisMaximum = 10f
                axisLineColor = Color.DKGRAY
                textColor = Color.BLACK
                typeface = Typeface.SANS_SERIF
                addLimitLine(
                    LimitLine(1.5f, "").apply {
                        lineColor = ContextCompat.getColor(context, R.color.del)
                        lineWidth = 2f
                        enableDashedLine(10f, 10f, 0f)
                        textColor = Color.BLACK
                        textSize = 12f
                        labelPosition = LimitLine.LimitLabelPosition.RIGHT_BOTTOM
                    }
                )
            }

            legend.apply {
                isEnabled = true
                setCustom(listOf(
                    LegendEntry().apply {
                        formColor = ContextCompat.getColor(context, R.color.del)
                        label = "Unhealthy"
                        form = Legend.LegendForm.CIRCLE
                    },
                    LegendEntry().apply {
                        formColor = ContextCompat.getColor(context, R.color.orange)
                        label = "Stressed"
                        form = Legend.LegendForm.CIRCLE
                    },
                    LegendEntry().apply {
                        formColor = ContextCompat.getColor(context, R.color.darkG)
                        label = "Healthy"
                        form = Legend.LegendForm.CIRCLE
                    }
                ))

                verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
                horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
                orientation = Legend.LegendOrientation.HORIZONTAL
                setDrawInside(false)
            }
            axisRight.isEnabled = false
            description.isEnabled = false
            setTouchEnabled(true)
            setPinchZoom(true)
            animateXY(1000, 1000)

            val marker = CustomMarkerView(context, R.layout.marker)
            marker.chartView = this
            this.marker = marker


            invalidate()
        }
    }
}