package com.dama.plantpal

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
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
import org.json.JSONArray
import org.json.JSONObject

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
    private lateinit var delButton: TextView
    private lateinit var plantRef: DatabaseReference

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
        delButton = findViewById(R.id.deleteButton)
        expansionStates = mutableMapOf(
            expandableCard.id to false,
            careExpandableCard.id to false
        )

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()
        plantName = intent.getStringExtra("PLANT_NAME") ?: "Default Plant"

        headerLayout.setOnClickListener { toggleExpandable(expandableCard, arrowIcon) }
        careHeaderLayout.setOnClickListener { toggleExpandable(careExpandableCard, careArrowIcon) }
        describeHeaderLayout.setOnClickListener { toggleExpandable(descriptionExpandableCard, describeArrowIcon) }
        reAssessPlant.setOnClickListener {
            startActivity(Intent(this, AssessPlantActivity::class.java))
        }

        val userId = auth.currentUser?.uid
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

        loadPlantData()
    }

    private fun loadPlantData() {
        val userId = auth.currentUser?.uid ?: return finish()
        val plantRef = database.reference.child("users").child(userId).child("plants").child(plantName)
        plantRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return finish()
                val iotId = snapshot.child("IotId").getValue(String::class.java) ?: return finish()

                infoContainer.visibility = if (iotId != "None") View.VISIBLE else View.GONE
                val plantIdJsonString = snapshot.child("plantId").getValue(String::class.java) ?: ""
                val (watering, soil, light) = extractCareInstructions(plantIdJsonString)
                wateringInstruction.text = watering
                soilInstruction.text = soil
                lightInstruction.text = light

                val imageUrl = snapshot.child("image").getValue(String::class.java)
                val plantBookJson = snapshot.child("plantBook").getValue(String::class.java) ?: ""
                plantBook = Gson().fromJson(plantBookJson, PlantBook::class.java)

                val dataUtils = PlantDataUtils()
                val (commonName, scientificName) = dataUtils.extractNames(plantIdJsonString, plantName)
                plantNickname.text = commonName.capitalizeEachWord()
                plantSpecies.text = "(${scientificName.capitalizeEachWord()})"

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
                            params.topMargin = if (anyOrange) resources.getDimensionPixelSize(R.dimen.margin_orange) else resources.getDimensionPixelSize(R.dimen.margin_default)
                            idealConditionsCard.layoutParams = params

                            fluctuationWarning.visibility = if (anyOrange) View.VISIBLE else View.GONE
                            idealHumidity.text = "${plantBook.min_env_humid}% – ${plantBook.max_env_humid}%"
                            idealTemp.text = "${plantBook.min_temp}°C – ${plantBook.max_temp}°C"
                            idealSoilMoisture.text = "${plantBook.min_soil_moist}% – ${plantBook.max_soil_moist}%"
                            idealLight.text = "${plantBook.min_light_lux} – ${plantBook.max_light_lux} lux"

                            block.text = extractDescription(plantIdJsonString)
                            commonNames.text = extractCommonNames(plantIdJsonString)
                            synonym.text = extractSynonyms(plantIdJsonString)
                            commonUses.text = extractCommonUses(plantIdJsonString)
                            culturalSignificance.text = extractCulturalSignificance(plantIdJsonString)
                            toxicity.text = extractToxicity(plantIdJsonString)
                            edibleParts.text = extractEdibleParts(plantIdJsonString).capitalizeEachWord()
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

    private fun extractToxicity(jsonString: String): String {
        return try {
            JSONObject(jsonString).getJSONObject("result").getJSONObject("classification")
                .getJSONArray("suggestions").getJSONObject(0).optJSONObject("details")
                ?.optString("toxicity", "No toxicity information.") ?: ""
        } catch (e: Exception) {
            "Error loading toxicity data."
        }
    }

    private fun extractEdibleParts(jsonString: String): String {
        return try {
            val edibleParts = JSONObject(jsonString).getJSONObject("result").getJSONObject("classification")
                .getJSONArray("suggestions").getJSONObject(0).optJSONObject("details")?.opt("edible_parts")
            when {
                edibleParts == null -> "No edible parts information."
                edibleParts is JSONArray -> (0 until edibleParts.length()).joinToString(", ") { edibleParts.getString(it) }
                else -> edibleParts.toString()
            }
        } catch (e: Exception) {
            "Error loading edible parts."
        }
    }

    private fun extractCulturalSignificance(jsonString: String): String {
        return try {
            JSONObject(jsonString).getJSONObject("result").getJSONObject("classification")
                .getJSONArray("suggestions").getJSONObject(0).optJSONObject("details")
                ?.optString("cultural_significance", "Cultural significance not available.") ?: ""
        } catch (e: Exception) {
            "Error loading cultural significance."
        }
    }

    private fun extractCareInstructions(jsonString: String): Triple<String, String, String> {
        return try {
            val details = JSONObject(jsonString).getJSONObject("result").getJSONObject("classification")
                .getJSONArray("suggestions").getJSONObject(0).getJSONObject("details")
            Triple(
                details.optString("best_watering", "Watering information not available"),
                details.optString("best_soil_type", "Soil information not available"),
                details.optString("best_light_condition", "Light information not available")
            )
        } catch (e: Exception) {
            Triple("Error loading data", "Error loading data", "Error loading data")
        }
    }

    private fun extractDescription(jsonString: String): String {
        return try {
            JSONObject(jsonString).getJSONObject("result").getJSONObject("classification")
                .getJSONArray("suggestions").getJSONObject(0).optJSONObject("details")
                ?.optJSONObject("description")?.optString("value", "Description not available.") ?: ""
        } catch (e: Exception) {
            "Error loading description."
        }
    }

    private fun extractCommonUses(jsonString: String): String {
        return try {
            JSONObject(jsonString).getJSONObject("result").getJSONObject("classification")
                .getJSONArray("suggestions").getJSONObject(0).optJSONObject("details")
                ?.optString("common_uses", "Common uses not available.") ?: ""
        } catch (e: Exception) {
            "Error loading common uses."
        }
    }

    private fun extractCommonNames(jsonString: String): String {
        return try {
            val names = JSONObject(jsonString).getJSONObject("result").getJSONObject("classification")
                .getJSONArray("suggestions").getJSONObject(0).optJSONObject("details")
                ?.optJSONArray("common_names")?.let { array ->
                    (0 until minOf(4, array.length())).map { array.getString(it) }
                } ?: emptyList()
            if (names.isEmpty()) "No common names available." else names.joinToString(", ")
        } catch (e: Exception) {
            "Error loading common names."
        }
    }

    private fun extractSynonyms(jsonString: String): String {
        return try {
            val synonyms = JSONObject(jsonString).getJSONObject("result").getJSONObject("classification")
                .getJSONArray("suggestions").getJSONObject(0).optJSONObject("details")
                ?.optJSONArray("synonyms")?.let { array ->
                    (0 until minOf(4, array.length())).map { array.getString(it) }
                } ?: emptyList()
            if (synonyms.isEmpty()) "No synonyms available." else synonyms.joinToString(", ")
        } catch (e: Exception) {
            "Error loading synonyms."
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

