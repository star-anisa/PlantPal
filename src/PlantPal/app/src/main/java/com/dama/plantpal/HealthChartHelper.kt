import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.ContextCompat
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
import com.google.firebase.database.DataSnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class HealthChartHelper(private val activity: Activity) {
    private val diseaseStatusText: TextView by lazy { activity.findViewById(R.id.diseaseStatusText) }
    private val healthChart: LineChart by lazy { activity.findViewById(R.id.healthChart) }
    private val spinner: Spinner by lazy { activity.findViewById(R.id.timeframeSpinner) }

    private var healthDataMap: Map<String, Any> = emptyMap()
    private val durations = arrayOf("2 Days", "7 Days", "14 Days", "1 Month")

    init {
        setupSpinner()
    }

    private fun setupSpinner() {
        val adapter = ArrayAdapter(
            activity,
            android.R.layout.simple_spinner_item,
            durations
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        spinner.apply {
            this.adapter = adapter
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val durationDays = when (position) {
                        0 -> 2
                        1 -> 7
                        2 -> 14
                        3 -> 30
                        else -> 2
                    }
                    displayHealthChart(healthDataMap, durationDays)
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
    }

    fun setHealthData(data: Map<String, Any>) {
        this.healthDataMap = data
        displayHealthChart(data, 2)
    }

    fun setDiseaseStatus(healthValue: Float?) {
        val (status, color) = when {
            healthValue == null -> Pair("Status: Not available", R.color.gray)
            healthValue < 1f -> Pair("Unhealthy", R.color.del)
            healthValue in 1f..1.5f -> Pair("Stressed", R.color.orange)
            else -> Pair("Healthy", R.color.darkG)
        }

        diseaseStatusText.text = status
        diseaseStatusText.setTextColor(ContextCompat.getColor(activity, color))
    }

    fun daysBetween(date1: Date, date2: Date): Int {
        val diff = date2.time - date1.time
        return TimeUnit.MILLISECONDS.toDays(diff).toInt()
    }

    fun displayHealthChart(data: Map<String, Any>, selectedDuration: Int) {
        val circleColors = mutableListOf<Int>()
        val entries = mutableListOf<Entry>()
        val labels = mutableListOf<String>()
        val dateFormat = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())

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
            val color = getColorForValue(clampedValue)
            circleColors.add(color)
            labels.add(SimpleDateFormat("dd MMM", Locale.getDefault()).format(pair.first))

        }

        val dataSet = LineDataSet(entries, "Health Index").apply {
            color = Color.DKGRAY
            lineWidth = 2f
            setDrawCircles(true)
            setCircleColors(circleColors)
            valueTextColor = Color.BLACK
            setDrawCircleHole(true)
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
    private fun getColorForValue(value: Float): Int {
        return when {
            value < 1f -> ContextCompat.getColor(activity, R.color.del)
            value <= 1.5f -> ContextCompat.getColor(activity, R.color.orange)
            else -> ContextCompat.getColor(activity, R.color.darkG)
        }
    }

    fun parseLatestHealthData(snapshot: DataSnapshot): Pair<Float?, String?> {
        val latestHealthIndex = snapshot.child("latestHealthIndex").value as? Map<String, Any>
        return Pair(
            latestHealthIndex?.get("value")?.toString()?.toFloatOrNull(),
            latestHealthIndex?.get("timestamp") as? String
        )
    }

    fun formatHealthDate(timestamp: String?): String {
        if (timestamp.isNullOrEmpty()) return "Not available"

        return try {
            val dateFormat = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
            val date = dateFormat.parse(timestamp)
            SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(date)
        } catch (e: Exception) {
            "--"
        }
    }

    fun updateHealthStatusViews(healthValue: Float?, timestamp: String?) {
        val formattedDate = if (healthValue != null && timestamp != null) {
            formatHealthDate(timestamp)
        } else {
            "Not available"
        }

        setDiseaseStatus(healthValue)

        val warningView = activity.findViewById<TextView>(R.id.diseaseWarning)
        warningView.visibility = if (healthValue != null && healthValue < 1f) View.VISIBLE else View.GONE

        val lastEvaluatedText = activity.findViewById<TextView>(R.id.lastEvaluatedText)
        lastEvaluatedText.text =  "Last evaluated: $formattedDate"
    }
}