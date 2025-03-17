package com.dama.plantpal

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit


class PlantProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var plantName: String
    private lateinit var plantNickname: TextView
    private lateinit var plantSpecies: TextView
    private lateinit var latestPlantImage: ImageView
    private lateinit var humidityBox: CardView
    private lateinit var temperatureBox: CardView
    private lateinit var waterBox: CardView
    private lateinit var lightBox: CardView
    private lateinit var idealConditionsCard: ConstraintLayout
    private lateinit var humidityText: TextView
    private lateinit var temperatureText: TextView
    private lateinit var waterText: TextView
    private lateinit var lightText: TextView
    private lateinit var statusHumidity: TextView
    private lateinit var statusTemperature: TextView
    private lateinit var statusWater: TextView
    private lateinit var statusLight: TextView
    private lateinit var infoContainer: LinearLayout
    private lateinit var describeHeaderLayout: LinearLayout
    private lateinit var headerLayout: LinearLayout
    private lateinit var careHeaderLayout: LinearLayout
    private lateinit var arrowIcon: ImageView
    private lateinit var plantBook: PlantBook
    private lateinit var fluctuationWarning: TextView
    private lateinit var expandableCard: CardView
    private lateinit var idealHumidity: TextView
    private lateinit var idealTemp: TextView
    private lateinit var idealSoilMoisture: TextView
    private lateinit var idealLight: TextView
    private lateinit var lightInstruction: TextView
    private lateinit var soilInstruction: TextView
    private lateinit var wateringInstruction: TextView
    private lateinit var expansionStates: MutableMap<Int, Boolean>
    private lateinit var careArrowIcon: ImageView
    private lateinit var careExpandableCard: CardView
    private lateinit var describeContainer: ConstraintLayout
    private lateinit var describeHeaderCard: CardView
    private lateinit var descriptionExpandableCard: CardView
    private lateinit var describeArrowIcon: ImageView
    private lateinit var block: TextView
    private lateinit var synonym: TextView
    private lateinit var commonNames: TextView
    private lateinit var commonUses: TextView
    private lateinit var culturalSignificance: TextView
    private lateinit var toxicity: TextView
    private lateinit var edibleParts: TextView
    private lateinit var propInstruction: TextView
    private lateinit var reAssessPlant: TextView
    private lateinit var reassessHealthIndexButton : TextView
    private lateinit var delButton: TextView
    private lateinit var taxonomy: TextView
    private lateinit var plantRef: DatabaseReference
    private lateinit var sensorViewButton: TextView
    private lateinit var diseaseViewButton: TextView
    private lateinit var sensorViewCard: CardView
    private lateinit var diseaseViewCard: CardView
    private lateinit var healthChart: LineChart
    private lateinit var lastEvaluatedText: TextView
    private lateinit var timeframeSpinner: Spinner
    private lateinit var diseaseStatusText: TextView
    private var healthDataMap: Map<String, Any> = emptyMap()
    private lateinit var reassessLauncher: ActivityResultLauncher<Intent>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plant_profile)

        plantNickname = findViewById(R.id.plantNickname)
        plantSpecies = findViewById(R.id.plantSpecies)
        latestPlantImage = findViewById(R.id.latestPlantImage)
        humidityBox = findViewById(R.id.humidityBox)
        temperatureBox = findViewById(R.id.temperatureBox)
        waterBox = findViewById(R.id.waterBox)
        lightBox = findViewById(R.id.lightBox)
        humidityText = findViewById(R.id.textView5)
        temperatureText = findViewById(R.id.textView6)
        waterText = findViewById(R.id.textView7)
        lightText = findViewById(R.id.textView8)
        statusHumidity = findViewById(R.id.statusHumidity)
        statusTemperature = findViewById(R.id.statusTemperature)
        statusWater = findViewById(R.id.statusWater)
        statusLight = findViewById(R.id.statusLight)
        infoContainer = findViewById(R.id.infoContainer)
        arrowIcon = findViewById(R.id.arrowIcon)
        fluctuationWarning = findViewById(R.id.fluctuationWarning)
        idealConditionsCard = findViewById(R.id.idealConditionsContainer)
        describeHeaderLayout = findViewById(R.id.describeHeaderLayout)
        careHeaderLayout = findViewById(R.id.careHeaderLayout)
        expandableCard = findViewById(R.id.expandableCard)
        idealHumidity = findViewById(R.id.idealHumidity)
        idealTemp = findViewById(R.id.idealTemp)
        idealSoilMoisture = findViewById(R.id.idealSoilMoisture)
        idealLight = findViewById(R.id.idealLight)
        lightInstruction = findViewById(R.id.lightInstruction)
        soilInstruction = findViewById(R.id.soilInstruction)
        wateringInstruction = findViewById(R.id.wateringInstruction)
        careArrowIcon = findViewById(R.id.careArrowIcon)
        careExpandableCard = findViewById(R.id.careExpandableCard)
        describeContainer = findViewById(R.id.describeContainer)
        describeHeaderCard = findViewById(R.id.describeHeaderCard)
        descriptionExpandableCard = findViewById(R.id.descriptionExpandableCard)
        headerLayout = findViewById(R.id.headerLayout)
        describeArrowIcon = findViewById(R.id.describeArrowIcon)
        block = findViewById(R.id.block)
        synonym = findViewById(R.id.synonym)
        commonNames = findViewById(R.id.commonName)
        commonUses = findViewById(R.id.commonUses)
        culturalSignificance = findViewById(R.id.culture)
        edibleParts = findViewById(R.id.edibleParts)
        toxicity = findViewById(R.id.toxicity)
        propInstruction = findViewById(R.id.propInstruction)
        reAssessPlant = findViewById(R.id.reAssessButton)
        reassessHealthIndexButton = findViewById(R.id.reassessHealthIndexButton)
        delButton = findViewById(R.id.deleteButton)
        taxonomy = findViewById(R.id.taxonomy)
        sensorViewButton = findViewById(R.id.sensorViewButton)
        diseaseViewButton = findViewById(R.id.diseaseViewButton)
        diseaseStatusText = findViewById(R.id.diseaseStatusText)
        sensorViewCard = findViewById(R.id.sensorViewCard)
        diseaseViewCard = findViewById(R.id.diseaseViewCard)
        lastEvaluatedText = findViewById(R.id.lastEvaluatedText)
        healthChart = findViewById(R.id.healthChart)
        expansionStates = mutableMapOf(
            expandableCard.id to false,
            careExpandableCard.id to false
        )
        timeframeSpinner = findViewById(R.id.timeframeSpinner)
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()
        plantName = intent.getStringExtra("PLANT_NAME") ?: "Default Plant"
        Log.d("confusuuused",plantName)
        val durations = arrayOf("2 Days", "7 Days", "14 Days", "1 Month")
        val spinner: Spinner = findViewById(R.id.timeframeSpinner)

        headerLayout.setOnClickListener { toggleExpandable(expandableCard, arrowIcon) }
        careHeaderLayout.setOnClickListener { toggleExpandable(careExpandableCard, careArrowIcon) }
        describeHeaderLayout.setOnClickListener { toggleExpandable(descriptionExpandableCard, describeArrowIcon) }
        reAssessPlant.setOnClickListener {
            startActivity(Intent(this, AssessPlantActivity::class.java))
        }

        val userId = auth.currentUser?.uid
        if (userId != null) {
            Log.d("user id", userId)
        }
        plantRef = database.reference.child("users").child(userId!!).child("plants").child(plantName)
        delButton.setOnClickListener {
            plantRef.removeValue().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Data deleted successfully", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this, HomePageActivity::class.java)
                    startActivity(intent)
                } else {
                    Toast.makeText(this, "Failed to delete data", Toast.LENGTH_SHORT).show()
                }
            }
        }
        val adapter: ArrayAdapter<String> = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            durations
        )
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedOption = parent?.getItemAtPosition(position).toString()
                val durationDays = when (selectedOption) {
                    "2 Days" -> 2
                    "7 Days" -> 7
                    "14 Days" -> 14
                    "1 Month" -> 30
                    else -> 2
                }
                displayHealthChart(healthDataMap, durationDays)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        reassessLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result: ActivityResult ->
            if (result.resultCode == RESULT_OK) {
                loadPlantData()
            }
        }

        reassessHealthIndexButton.setOnClickListener {
            val intent = Intent(this, CameraActivity::class.java).apply {
                putExtra("cameraType", "reassess")
                putExtra("plantName", plantName)
                putExtra("userId", userId)
                Log.d("testing", plantName + userId)
            }
            reassessLauncher.launch(intent)
        }

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        sensorViewButton.setOnClickListener {
            if (it.isEnabled) {
                it.background = ContextCompat.getDrawable(this, R.drawable.dark_button)
                diseaseViewButton.background = ContextCompat.getDrawable(this, R.drawable.light_button)
                diseaseViewButton.setTextColor(ContextCompat.getColor(this, R.color.darkG))
                sensorViewCard.visibility = View.VISIBLE
                sensorViewButton.setTextColor(ContextCompat.getColor(this, android.R.color.white))
                diseaseViewCard.visibility = View.GONE
            }
        }

        diseaseViewButton.setOnClickListener {
            sensorViewButton.background = ContextCompat.getDrawable(this, R.drawable.light_button)
            sensorViewButton.setTextColor(ContextCompat.getColor(this, R.color.darkG))
            it.background = ContextCompat.getDrawable(this, R.drawable.dark_button)
            sensorViewCard.visibility = View.GONE
            diseaseViewButton.setTextColor(ContextCompat.getColor(this, android.R.color.white))
            diseaseViewCard.visibility = View.VISIBLE
        }
        loadPlantData()
   }
    private fun displayHealthChart(data: Map<String, Any>, selectedDuration: Int) {
        val entries = mutableListOf<Entry>()
        val labels = mutableListOf<String>()
        val dateFormat = SimpleDateFormat("dd-MM-yyyy-HH:mm", Locale.getDefault())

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
            entries.add(Entry(index.toFloat(), pair.second))
            labels.add(SimpleDateFormat("dd MMM", Locale.getDefault()).format(pair.first))
        }

        val redColor = ContextCompat.getColor(this, R.color.del)
        val orangeColor = ContextCompat.getColor(this, R.color.orange)
        val greenColor = ContextCompat.getColor(this, R.color.darkG)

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
                granularity = 0.5f
                axisMinimum = 0f
                axisMaximum = 2.5f
                axisLineColor = Color.DKGRAY
                textColor = Color.BLACK
                typeface = Typeface.SANS_SERIF
                addLimitLine(
                    LimitLine(1.5f, "Health Threshold").apply {
                        lineColor = ContextCompat.getColor(this@PlantProfileActivity, R.color.del)
                        lineWidth = 2f
                        enableDashedLine(10f, 10f, 0f)
                        textColor = Color.BLACK
                        textSize = 12f
                        labelPosition = LimitLine.LimitLabelPosition.RIGHT_BOTTOM
                    }
                )
            }

            legend.setCustom(listOf(
                LegendEntry().apply {
                    formColor = ContextCompat.getColor(this@PlantProfileActivity, R.color.del)
                    label = "Unhealthy"
                    form = Legend.LegendForm.CIRCLE
                },
                LegendEntry().apply {
                    formColor = ContextCompat.getColor(this@PlantProfileActivity, R.color.orange)
                    label = "Stressed"
                    form = Legend.LegendForm.CIRCLE
                },
                LegendEntry().apply {
                    formColor = ContextCompat.getColor(this@PlantProfileActivity, R.color.darkG)
                    label = "Healthy"
                    form = Legend.LegendForm.CIRCLE
                }
            ))

            axisRight.isEnabled = false
            description.isEnabled = false
            setTouchEnabled(true)
            setPinchZoom(true)
            animateXY(1000, 1000)

            val marker = CustomMarkerView(this@PlantProfileActivity, R.layout.marker)
            marker.chartView = this
            this.marker = marker


            invalidate()
        }

    }

    private fun daysBetween(date1: Date, date2: Date): Int {
        val diff = date2.time - date1.time
        return TimeUnit.MILLISECONDS.toDays(diff).toInt()
    }

    private fun loadPlantData() {
        val userId = auth.currentUser?.uid ?: return finish()
        val plantRef = database.reference.child("users").child(userId).child("plants").child(plantName)
        plantRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return finish()
                healthDataMap = snapshot.child("healthIndexesWithTimestamp").value as? Map<String, String> ?: return

                displayHealthChart(healthDataMap, 2)
                val iotId = snapshot.child("IotId").getValue(String::class.java) ?: return finish()

                val latestHealthIndex = snapshot.child("latestHealthIndex").value as? Map<String, Any>
                val timestamp = latestHealthIndex?.get("timestamp") as? String
                val formattedDate = if (timestamp != null) {
                    try {
                        val dateFormat = SimpleDateFormat("dd-MM-yyyy-HH:mm", Locale.getDefault())
                        val date = dateFormat.parse(timestamp)
                        SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(date)
                    } catch (e: Exception) {
                        "--"
                    }
                } else "--"
                lastEvaluatedText.text = "Last evaluated: $formattedDate"
                val healthValue = latestHealthIndex?.get("value")?.toString()?.toFloatOrNull() ?: 0f
                when {
                    healthValue < 1f -> setDiseaseStatus("Unhealthy", R.color.del)
                    healthValue in 1f..1.5f -> setDiseaseStatus("Stressed", R.color.orange)
                    else -> setDiseaseStatus("Healthy", R.color.darkG)
                }
                val diseaseWarning = findViewById<TextView>(R.id.diseaseWarning)
                diseaseWarning.visibility = if (healthValue < 1f) View.VISIBLE else View.GONE
                infoContainer.visibility = if (iotId != "None") View.VISIBLE else View.GONE
                if (iotId == "None") {
                    sensorViewButton.isEnabled = false
                    sensorViewButton.alpha = 0.5f
                    sensorViewCard.visibility = View.GONE
                    diseaseViewCard.visibility = View.VISIBLE
                    diseaseViewButton.performClick()
                } else {
                    sensorViewButton.isEnabled = true
                    sensorViewButton.alpha = 1f
                    sensorViewButton.performClick()
                }

                wateringInstruction.text = snapshot.child("best_watering").getValue(String::class.java) ?: "Not available"
                soilInstruction.text = snapshot.child("best_soil_type").getValue(String::class.java) ?: "Not available"
                lightInstruction.text = snapshot.child("best_light_condition").getValue(String::class.java) ?: "Not available"

                block.text = snapshot.child("description").getValue(String::class.java) ?: "Description not available"
                commonNames.text = snapshot.child("commonNames")
                    .getValue(object : GenericTypeIndicator<List<String>>() {})
                    ?.let { list ->
                        when {
                            list.isEmpty() -> "No common names available"
                            else -> list.joinToString(", ").capitalizeEachWord()
                        }
                    } ?: "No common names available"
                synonym.text = snapshot.child("synonyms")
                    .getValue(object : GenericTypeIndicator<List<String>>() {})
                    ?.let { list ->
                        when {
                            list.isEmpty() -> "No synonyms available"
                            else -> {
                                val firstFive = list.take(5)
                                firstFive.joinToString(", ").capitalizeEachWord() +
                                        if (list.size > 5) "..." else ""
                            }
                        }
                    } ?: "No synonyms available"
                propInstruction.text = snapshot.child("propagation_methods")
                    .getValue(object : GenericTypeIndicator<List<String>>() {})
                    ?.let { list ->
                        when {
                            list.isEmpty() -> "No propagation methods available"
                            else -> list.joinToString(", ").capitalizeEachWord()
                        }
                    } ?: "No synonyms available"
                val taxonomyData = snapshot.child("taxonomy").getValue(Taxonomy::class.java)
                taxonomy.text = taxonomyData?.let {
                    """
    Class: ${it.className}
    Genus: ${it.genus}
    Family: ${it.family}
    Order: ${it.order}
    Phylum: ${it.phylum}
    Kingdom: ${it.kingdom}
    """.trimIndent()
                } ?: "No taxonomy details available"
                commonUses.text = snapshot.child("common_uses").getValue(String::class.java) ?: "No common uses available"
                toxicity.text = snapshot.child("toxicity").getValue(String::class.java) ?: "No toxicity info available"
                culturalSignificance.text = snapshot.child("cultural_significance").getValue(String::class.java) ?: "No cultural significance available"
                edibleParts.text = snapshot.child("edible_parts")
                    .getValue(object : GenericTypeIndicator<List<String>>() {})
                    ?.let { list ->
                        when {
                            list.isEmpty() -> "No edible parts available"
                            else -> list.joinToString(", ").capitalizeEachWord()
                        }
                    } ?: "No edible parts available"

                val minEnvHumid = snapshot.child("min_env_humid").getValue(Int::class.java) ?: 0
                val maxEnvHumid = snapshot.child("max_env_humid").getValue(Int::class.java) ?: 0
                val minTemp = snapshot.child("min_temp").getValue(Int::class.java) ?: 0
                val maxTemp = snapshot.child("max_temp").getValue(Int::class.java) ?: 0
                val minSoilMoist = snapshot.child("min_soil_moist").getValue(Int::class.java) ?: 0
                val maxSoilMoist = snapshot.child("max_soil_moist").getValue(Int::class.java) ?: 0
                val minLightLux = snapshot.child("min_light_lux").getValue(Int::class.java) ?: 0
                val maxLightLux = snapshot.child("max_light_lux").getValue(Int::class.java) ?: 0

                idealHumidity.text = "$minEnvHumid% – $maxEnvHumid%"
                idealTemp.text = "$minTemp°C – $maxTemp°C"
                idealSoilMoisture.text = "$minSoilMoist% – $maxSoilMoist%"
                idealLight.text = "$minLightLux – $maxLightLux lux"

                if (iotId != "None") {
                    val deviceSensorsRef = database.reference.child("Sensors").child(iotId)
                    deviceSensorsRef.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(sensorSnapshot: DataSnapshot) {
                            val humidity = sensorSnapshot.child("humidityData").getValue(Int::class.java) ?: 0
                            val temp = sensorSnapshot.child("temperatureData").getValue(Int::class.java) ?: 0
                            val soilMoisture = sensorSnapshot.child("soilMoistureData").getValue(Int::class.java) ?: 0
                            val light = sensorSnapshot.child("luxData").getValue(Int::class.java) ?: 0

                            humidityText.text = "$humidity%"
                            temperatureText.text = "${temp}°C"
                            waterText.text = "$soilMoisture%"
                            lightText.text = light.toString()

                            val humidityIsOrange = updateSensorDisplay(humidityBox, statusHumidity, humidity, minEnvHumid, maxEnvHumid)
                            val tempIsOrange = updateSensorDisplay(temperatureBox, statusTemperature, temp, minTemp, maxTemp)
                            val waterIsOrange = updateSensorDisplay(waterBox, statusWater, soilMoisture, minSoilMoist, maxSoilMoist)
                            val lightIsOrange = updateSensorDisplay(lightBox, statusLight, light, minLightLux, maxLightLux)

                            val anyOrange = humidityIsOrange || tempIsOrange || waterIsOrange || lightIsOrange
                            val params = idealConditionsCard.layoutParams as ConstraintLayout.LayoutParams
                            params.topMargin = if (anyOrange) resources.getDimensionPixelSize(R.dimen.margin_orange)
                            else resources.getDimensionPixelSize(R.dimen.margin_default)
                            idealConditionsCard.layoutParams = params
                            fluctuationWarning.visibility = if (anyOrange) View.VISIBLE else View.GONE
                        }

                        override fun onCancelled(error: DatabaseError) {
                            Log.e("PlantProfileActivity", "Sensor data error: ${error.message}")
                        }
                    })
                }

                Glide.with(this@PlantProfileActivity)
                    .load(snapshot.child("image").getValue(String::class.java))
                    .apply(RequestOptions.bitmapTransform(RoundedCorners(16)))
                    .into(latestPlantImage)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("PlantProfileActivity", "Error loading data: ${error.message}")
                finish()
            }
        })
    }

    companion object {
        private const val REQUEST_REASSESS = 1
    }


    private fun setDiseaseStatus(status: String, colorRes: Int) {
        diseaseStatusText.text = status
        diseaseStatusText.setTextColor(ContextCompat.getColor(this, colorRes))
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_REASSESS && resultCode == RESULT_OK) {
            loadPlantData()
        }
    }
    private fun updateSensorDisplay(box: CardView, statusText: TextView, currentValue: Int, min: Int, max: Int): Boolean {
        val buffer = (max - min).let { when {
            it <= 0 -> 0
            it < 10 -> 1
            else -> (it * 0.1).toInt()
        }}
        val (backgroundRes, status) = when {
            currentValue < min -> Pair(R.drawable.red, "Low")
            currentValue > max -> Pair(R.drawable.red, "High")
            currentValue <= min + buffer || currentValue >= max - buffer -> Pair(R.drawable.orange, if (currentValue <= min + buffer) "Low" else "High")
            else -> Pair(R.drawable.green, "Ideal")
        }
        box.background = ContextCompat.getDrawable(this, backgroundRes)
        statusText.text = status
        return backgroundRes == R.drawable.orange
    }

    private fun toggleExpandable(sectionKey: CardView, arrowIcon: ImageView) {
        val isExpanded = expansionStates[sectionKey.id] ?: false
        sectionKey.visibility = if (isExpanded) View.GONE else View.VISIBLE
        arrowIcon.rotation = if (isExpanded) 0f else 180f
        expansionStates[sectionKey.id] = !isExpanded
    }

    data class PlantBook(
        val pid: String,
        val display_pid: String,
        val alias: String,
        val category: String,
        val max_light_mmol: Int,
        val min_light_mmol: Int,
        val max_light_lux: Int,
        val min_light_lux: Int,
        val max_temp: Int,
        val min_temp: Int,
        val max_env_humid: Int,
        val min_env_humid: Int,
        val max_soil_moist: Int,
        val min_soil_moist: Int,
        val max_soil_ec: Int,
        val min_soil_ec: Int,
        val image_url: String
    )

    private fun String.capitalizeEachWord(): String {
        return this.split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }
}

