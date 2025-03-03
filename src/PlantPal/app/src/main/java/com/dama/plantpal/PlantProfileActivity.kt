package com.dama.plantpal

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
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

    // Sensor boxes
    private lateinit var humidityBox: LinearLayout
    private lateinit var temperatureBox: LinearLayout
    private lateinit var waterBox: LinearLayout
    private lateinit var lightBox: LinearLayout

    // Sensor TextViews
    private lateinit var humidityText: TextView
    private lateinit var temperatureText: TextView
    private lateinit var waterText: TextView
    private lateinit var lightText: TextView

    // Container for sensor info
    private lateinit var infoContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plant_profile)

        // Initialize views
        plantNickname = findViewById(R.id.plantNickname)
        plantSpecies = findViewById(R.id.plantSpecies)
        latestPlantImage = findViewById(R.id.latestPlantImage)

        // Sensor boxes
        humidityBox = findViewById(R.id.humidityBox)
        temperatureBox = findViewById(R.id.temperatureBox)
        waterBox = findViewById(R.id.waterBox)
        lightBox = findViewById(R.id.lightBox)

        // Sensor TextViews
        humidityText = findViewById(R.id.textView5)
        temperatureText = findViewById(R.id.textView6)
        waterText = findViewById(R.id.textView7)
        lightText = findViewById(R.id.textView8)

        // Sensor info container
        infoContainer = findViewById(R.id.infoContainer)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        // Get plant name from intent
        plantName = intent.getStringExtra("PLANT_NAME") ?: "Default Plant"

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

                // Get IoT device ID from plant data
                val iotId = snapshot.child("IotId").getValue(String::class.java) ?: run {
                    Log.e("PlantProfileActivity", "IotId not found")
                    finish()
                    return
                }

                // If sensor data exists, show container; if not, hide it.
                if (iotId != "None") {
                    infoContainer.visibility = View.VISIBLE
                } else {
                    infoContainer.visibility = View.GONE
                }

                // Get plant data (plantId, image, plantBook)
                val plantIdJsonString = snapshot.child("plantId").getValue(String::class.java) ?: ""
                val imageUrl = snapshot.child("image").getValue(String::class.java)
                val plantBookJson = snapshot.child("plantBook").getValue(String::class.java) ?: ""
                val plantBook = Gson().fromJson(plantBookJson, PlantBook::class.java)

                // Extract names (using a helper utility assumed to be available)
                val dataUtils = PlantDataUtils()
                val (commonName, scientificName) = dataUtils.extractNames(plantIdJsonString, plantName)

                // Update UI with plant data
                plantNickname.text = commonName.capitalizeEachWord()
                plantSpecies.text = "(${scientificName.capitalizeEachWord()})"

                // Load plant image using Glide
                Glide.with(this@PlantProfileActivity)
                    .load(imageUrl)
                    .apply(RequestOptions.bitmapTransform(RoundedCorners(16)))
                    .placeholder(R.drawable.header)
                    .error(R.drawable.login_page_image)
                    .into(latestPlantImage)

                // Only fetch and display sensor data if an IoT device is linked.
                if (iotId != "None") {
                    val deviceSensorsRef = database.reference.child("Sensors").child(iotId)
                    deviceSensorsRef.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(sensorSnapshot: DataSnapshot) {
                            val humidity = sensorSnapshot.child("humidityData").getValue(Int::class.java) ?: 0
                            val temp = sensorSnapshot.child("temperatureData").getValue(Int::class.java) ?: 0
                            val soilMoisture = sensorSnapshot.child("soilMoistureData").getValue(Int::class.java) ?: 0
                            val light = sensorSnapshot.child("luxData").getValue(Int::class.java) ?: 0

                            // Update sensor TextViews
                            humidityText.text = "$humidity%"
                            temperatureText.text = "${temp}°C"
                            waterText.text = "$soilMoisture%"
                            lightText.text = light.toString()

                            // Update background color of sensor boxes based on thresholds from plantBook
                            updateSensorBackground(humidityBox, humidity, plantBook.min_env_humid, plantBook.max_env_humid)
                            updateSensorBackground(temperatureBox, temp, plantBook.min_temp, plantBook.max_temp)
                            updateSensorBackground(waterBox, soilMoisture, plantBook.min_soil_moist, plantBook.max_soil_moist)
                            updateSensorBackground(lightBox, light, plantBook.min_light_lux, plantBook.max_light_lux)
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

    private fun updateSensorBackground(
        box: LinearLayout,
        currentValue: Int,
        min: Int,
        max: Int
    ) {
        val backgroundRes = when {
            // Critical thresholds: value is out of ideal range
            currentValue < min || currentValue > max -> R.drawable.red

            // Warning zones: within the buffer (10% of the range, or a minimum value)
            currentValue <= min + calculateBuffer(min, max) ||
                    currentValue >= max - calculateBuffer(min, max) -> R.drawable.orange

            // Ideal range: comfortably within the thresholds
            else -> R.drawable.green
        }
        box.background = ContextCompat.getDrawable(this, backgroundRes)
    }

    private fun calculateBuffer(min: Int, max: Int): Int {
        val range = max - min
        return when {
            range <= 0 -> 0 // Handle invalid or zero range
            range < 10 -> 1 // For small ranges, use a buffer of 1 unit
            else -> (range * 0.2).toInt() // 20% buffer for larger ranges
        }
    }

    // Data class to parse plantBook JSON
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

    // Extension function to capitalize each word in a string
    private fun String.capitalizeEachWord(): String {
        return this.split(" ").joinToString(" ") { word ->
            word.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase() else it.toString()
            }
        }
    }
}
