package com.dama.plantpal

import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.gson.Gson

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
    private lateinit var headerLayout: LinearLayout
    private lateinit var arrowIcon: ImageView
    private lateinit var plantBook: PlantBook
    private lateinit var fluctuationWarning:TextView
    private lateinit var expandableCard: CardView
    private lateinit var idealHumidity: TextView
    private lateinit var idealTemp: TextView
    private lateinit var idealSoilMoisture: TextView
    private lateinit var idealLight: TextView
    private var isExpanded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plant_profile)

        // Initialize views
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
        headerLayout = findViewById(R.id.headerLayout)
        expandableCard = findViewById(R.id.expandableCard)
        idealHumidity = findViewById(R.id.idealHumidity)
        idealTemp = findViewById(R.id.idealTemp)
        idealSoilMoisture = findViewById(R.id.idealSoilMoisture)
        idealLight = findViewById(R.id.idealLight)
        var layoutParams = idealConditionsCard.layoutParams as ViewGroup.MarginLayoutParams

        // Firebase setup
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()
        plantName = intent.getStringExtra("PLANT_NAME") ?: "Default Plant"

        // Set click listeners
        headerLayout.setOnClickListener { toggleExpandable() }

        // Load plant data
        loadPlantData()
    }

    private fun loadPlantData() {
        val userId = auth.currentUser?.uid ?: run {
            Log.e("PlantProfileActivity", "User not authenticated")
            finish()
            return
        }

        val plantRef = database.reference.child("users").child(userId).child("plants").child(plantName)
        plantRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    Log.e("PlantProfileActivity", "Plant data not found")
                    finish()
                    return
                }

                val iotId = snapshot.child("IotId").getValue(String::class.java) ?: run {
                    Log.e("PlantProfileActivity", "IotId not found")
                    finish()
                    return
                }

                infoContainer.visibility = if (iotId != "None") View.VISIBLE else View.GONE
                val plantIdJsonString = snapshot.child("plantId").getValue(String::class.java) ?: ""
                val imageUrl = snapshot.child("image").getValue(String::class.java)
                val plantBookJson = snapshot.child("plantBook").getValue(String::class.java) ?: ""
                plantBook = Gson().fromJson(plantBookJson, PlantBook::class.java)

                val dataUtils = PlantDataUtils()
                val (commonName, scientificName) = dataUtils.extractNames(plantIdJsonString, plantName)

                plantNickname.text = commonName.capitalizeEachWord()
                plantSpecies.text = "(${scientificName.capitalizeEachWord()})"

                // Load plant image
                Glide.with(this@PlantProfileActivity)
                    .load(imageUrl)
                    .apply(RequestOptions.bitmapTransform(RoundedCorners(16)))
                    .placeholder(R.drawable.header)
                    .error(R.drawable.login_page_image)
                    .into(latestPlantImage)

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


                            val humidityIsOrange = updateSensorDisplay(humidityBox, statusHumidity, humidity, plantBook.min_env_humid, plantBook.max_env_humid)
                            val tempIsOrange = updateSensorDisplay(temperatureBox, statusTemperature, temp, plantBook.min_temp, plantBook.max_temp)
                            val waterIsOrange = updateSensorDisplay(waterBox, statusWater, soilMoisture, plantBook.min_soil_moist, plantBook.max_soil_moist)
                            val lightIsOrange = updateSensorDisplay(lightBox, statusLight, light, plantBook.min_light_lux, plantBook.max_light_lux)

                            val anyOrange = humidityIsOrange || tempIsOrange || waterIsOrange || lightIsOrange
                            val params = idealConditionsCard.layoutParams as ConstraintLayout.LayoutParams
                            params.topMargin = if (anyOrange) {
                                resources.getDimensionPixelSize(R.dimen.margin_orange)
                            } else {
                                resources.getDimensionPixelSize(R.dimen.margin_default)
                            }
                            idealConditionsCard.layoutParams = params


                            fluctuationWarning.visibility = if (anyOrange) View.VISIBLE else View.GONE
                            idealHumidity.text = "${plantBook.min_env_humid}% – ${plantBook.max_env_humid}%"
                            idealTemp.text = "${plantBook.min_temp}°C – ${plantBook.max_temp}°C"
                            idealSoilMoisture.text = "${plantBook.min_soil_moist}% – ${plantBook.max_soil_moist}%"
                            idealLight.text = "${plantBook.min_light_lux} – ${plantBook.max_light_lux} lux"

                        }

                        override fun onCancelled(error: DatabaseError) {
                            Log.e("PlantProfileActivity", "Sensor data error: ${error.message}")
                        }
                    })
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("PlantProfileActivity", "Plant data error: ${error.message}")
                finish()
            }
        })
    }

    private fun updateSensorDisplay(box: CardView, statusText: TextView, currentValue: Int, min: Int, max: Int): Boolean {
        val buffer = calculateBuffer(min, max)
        val backgroundRes = when {
            currentValue < min || currentValue > max -> R.drawable.red
            currentValue <= min + buffer || currentValue >= max - buffer -> R.drawable.orange
            else -> R.drawable.green
        }
        box.background = ContextCompat.getDrawable(this, backgroundRes)
        val status = when {
            currentValue < min -> "Low"
            currentValue > max -> "High"
            else -> "Ideal"
        }
        statusText.text = status
        return backgroundRes == R.drawable.orange
    }

    private fun calculateBuffer(min: Int, max: Int): Int {
        val range = max - min
        return when {
            range <= 0 -> 0
            range < 10 -> 1
            else -> (range * 0.1).toInt()
        }
    }



    private fun toggleExpandable() {
        if (isExpanded) {
            collapseSection()
        } else {
            expandSection()
        }
        isExpanded = !isExpanded
    }

    private fun expandSection() {
        expandableCard.visibility = View.VISIBLE
        arrowIcon.rotation = 180f
    }

    private fun collapseSection() {
        expandableCard.visibility = View.GONE
        arrowIcon.rotation = 0f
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

