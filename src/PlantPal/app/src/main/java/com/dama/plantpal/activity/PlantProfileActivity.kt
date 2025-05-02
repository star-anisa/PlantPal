package com.dama.plantpal.activity

import com.dama.plantpal.utils.HealthChartHelper
import com.dama.plantpal.utils.PlantAlbumAdapter
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions
import com.dama.plantpal.utils.AlbumHelper
import com.dama.plantpal.R
import com.dama.plantpal.utils.SensorDataHelper
import com.dama.plantpal.utils.CareHelper
import com.dama.plantpal.utils.Config
import com.dama.plantpal.utils.DescribeHelper
import com.dama.plantpal.utils.DialogsHelper
import com.dama.plantpal.utils.DiseaseHelper
import com.dama.plantpal.utils.IdealConditionsHelper
import com.dama.plantpal.utils.capitalizeEachWord
import com.dama.plantpal.utils.showToast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.lang.ref.WeakReference

class PlantProfileActivity : AppCompatActivity() {
    private lateinit var healthChartHelper: HealthChartHelper
    private lateinit var sensorDataHelper: SensorDataHelper
    private lateinit var dialogsHelper: DialogsHelper
    private lateinit var idealConditionsHelper: IdealConditionsHelper
    private lateinit var careHelper: CareHelper
    private lateinit var diseaseHelper: DiseaseHelper
    private lateinit var describeHelper: DescribeHelper
    private lateinit var albumHelper: AlbumHelper
    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var nickname: String
    private lateinit var plantNickname: TextView
    private lateinit var plantSpecies: TextView
    private lateinit var latestPlantImage: ImageView
    private lateinit var diseaseHeaderLayout: LinearLayout
    private lateinit var infoContainer: LinearLayout
    private lateinit var addIotButton: TextView
    private lateinit var reassessHealthIndexButton : TextView
    private lateinit var delButton: TextView
    private lateinit var plantRef: DatabaseReference
    private lateinit var sensorViewButton: TextView
    private var sensorListener: ValueEventListener? = null
    private var currentSensorRef: DatabaseReference? = null
    private lateinit var diseaseViewButton: TextView
    private lateinit var sensorViewCard: CardView
    private lateinit var diseaseViewCard: CardView
    private lateinit var checkDiseaseButton: TextView
    private lateinit var iotIdText: TextView
    private lateinit var removeIotButton: TextView
    var healthDataMap: Map<String, Any> = emptyMap()
    private lateinit var reassessLauncher: ActivityResultLauncher<Intent>
    private lateinit var galleryLauncher: ActivityResultLauncher<Intent>
    private lateinit var diseaseCheckLauncher: ActivityResultLauncher<Intent>
    private lateinit var diseaseGalleryLauncher: ActivityResultLauncher<Intent>
    private lateinit var albumAdapter: PlantAlbumAdapter
    private lateinit var albumRecyclerView: RecyclerView
    private lateinit var editProfileImage: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plant_profile)
        healthChartHelper = HealthChartHelper(this)
        sensorDataHelper = SensorDataHelper(this)
        idealConditionsHelper = IdealConditionsHelper(this)
        careHelper = CareHelper(this)
        describeHelper = DescribeHelper(this)
        diseaseHelper = DiseaseHelper(this)
        albumHelper = AlbumHelper(this)
        plantNickname = findViewById(R.id.plantNickname)
        plantSpecies = findViewById(R.id.plantSpecies)
        latestPlantImage = findViewById(R.id.latestPlantImage)
        addIotButton = findViewById(R.id.addIotButton)
        infoContainer = findViewById(R.id.infoContainer)
        checkDiseaseButton = findViewById(R.id.checkDiseaseButton)
        diseaseHeaderLayout = findViewById(R.id.diseaseHeaderLayout)
        reassessHealthIndexButton = findViewById(R.id.reassessHealthIndexButton)
        delButton = findViewById(R.id.deleteButton)
        sensorViewButton = findViewById(R.id.sensorViewButton)
        diseaseViewButton = findViewById(R.id.diseaseViewButton)
        sensorViewCard = findViewById(R.id.sensorViewCard)
        diseaseViewCard = findViewById(R.id.diseaseViewCard)
        iotIdText = findViewById(R.id.iotIdText)
        removeIotButton = findViewById(R.id.removeIotButton)
        editProfileImage = findViewById(R.id.editProfileImage)
        albumRecyclerView = findViewById(R.id.rvPlantAlbum)
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()
        nickname = intent.getStringExtra("PLANT_NAME") ?: "Default Plant"
        removeIotButton.setOnClickListener {
            dialogsHelper.showRemoveDeviceConfirmation()
        }
        albumAdapter = PlantAlbumAdapter(emptyList())
        albumRecyclerView.adapter = albumAdapter

        editProfileImage.setOnClickListener { dialogsHelper.showImageSelectionDialog(albumHelper.getCurrentImageEntries()) }
        addIotButton.setOnClickListener { dialogsHelper.showAddDeviceDialog() }
        val backButton = findViewById<ImageView>(R.id.backButton)
        backButton.setOnClickListener {
            finish()
        }
        val userId = auth.currentUser?.uid
        plantRef = database.reference.child("users").child(userId!!).child("plants").child(nickname)
        if (userId != null) {
            Log.d("user id", userId)
        }
        dialogsHelper = DialogsHelper(
            this, WeakReference(this), plantRef, database, auth, nickname)
        diseaseCheckLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                loadPlantData()
            }
        }

        checkDiseaseButton.setOnClickListener {
            dialogsHelper.showDiseaseCheckSourceDialog(diseaseCheckLauncher, diseaseGalleryLauncher)
        }

        delButton.setOnClickListener {
            dialogsHelper.showDeleteConfirmationDialog()
        }

        diseaseGalleryLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                result.data?.data?.let { uri ->
                    val intent = Intent(this, CameraActivity::class.java).apply {
                        putExtra("galleryImageUri", uri.toString())
                        putExtra("assessmentType", "disease")
                        putExtra("nickname", nickname)
                        putExtra("userId", auth.currentUser?.uid)
                    }
                    diseaseCheckLauncher.launch(intent)
                }
            }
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
                putExtra("assessmentType", "reassess")
                putExtra("nickname", nickname)
                putExtra("userId", userId)
                Log.d("testing", nickname + userId)
            }
            reassessLauncher.launch(intent)
        }

        galleryLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                result.data?.data?.let { uri ->
                    val intent = Intent(this, CameraActivity::class.java).apply {
                        putExtra("galleryImageUri", uri.toString())
                        putExtra("assessmentType", "reassess")
                        putExtra("nickname", nickname)
                        putExtra("userId", auth.currentUser?.uid)
                    }
                    reassessLauncher.launch(intent)
                }
            }
        }

        reassessHealthIndexButton.setOnClickListener {
            dialogsHelper.showReassessmentSourceDialog(reassessLauncher, galleryLauncher)
        }

        sensorViewButton.setOnClickListener {
            if (it.isEnabled) {
                it.background = ContextCompat.getDrawable(this, R.drawable.dark_button)
                diseaseViewButton.background = ContextCompat.getDrawable(this,
                    R.drawable.light_button
                )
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

    override fun onRestart() {
        super.onRestart()
        recreate()
    }


    fun loadPlantData() {
        val userId = auth.currentUser?.uid ?: return finish()
        val plantRef = database.reference.child("users").child(userId).child("plants").child(nickname)

        plantRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    finish()
                    return
                }
                diseaseHelper.checkAndDisplayDiseaseInfo(snapshot)

                plantNickname.text = nickname.capitalizeEachWord()
                plantSpecies.text = snapshot.child("species").getValue(String::class.java) ?: "Unknown species".capitalizeEachWord()

                val iotId = snapshot.child("IotId").getValue(String::class.java) ?: "None"
                iotIdText.text = "IOT DEVICE: ${if (iotId == "None") "Not Connected" else iotId}"

                addIotButton.visibility = if (iotId == "None") View.VISIBLE else View.GONE
                removeIotButton.visibility = if (iotId != "None") View.VISIBLE else View.GONE
                if (iotId != "None") {
                    database.reference.child("Sensors").child(iotId)
                        .addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(sensorSnapshot: DataSnapshot) {
                                val connectedPlant = sensorSnapshot.child("connectedPlant").getValue(String::class.java)
                                iotIdText.text = "IOT DEVICE: $iotId"
                            }

                            override fun onCancelled(error: DatabaseError) {
                                iotIdText.text = "IOT DEVICE: $iotId"
                            }
                        })
                } else {
                    iotIdText.text = "IOT DEVICE: Not Connected"
                }
                if (iotId == "None") {
                    sensorViewButton.isEnabled = false
                    sensorViewButton.alpha = 0.5f
                    sensorViewButton.background = ContextCompat.getDrawable(this@PlantProfileActivity,
                        R.drawable.light_button
                    )
                    sensorViewButton.setTextColor(ContextCompat.getColor(this@PlantProfileActivity,
                        R.color.darkG
                    ))
                    sensorViewCard.visibility = View.GONE
                    diseaseViewCard.visibility = View.VISIBLE
                    diseaseViewButton.background = ContextCompat.getDrawable(this@PlantProfileActivity,
                        R.drawable.dark_button
                    )
                    diseaseViewButton.setTextColor(ContextCompat.getColor(this@PlantProfileActivity, android.R.color.white))
                } else {
                    sensorViewButton.isEnabled = true
                    sensorViewButton.alpha = 1f
                    sensorViewButton.background = ContextCompat.getDrawable(this@PlantProfileActivity,
                        R.drawable.dark_button
                    )
                    sensorViewButton.setTextColor(ContextCompat.getColor(this@PlantProfileActivity, android.R.color.white))
                    sensorViewButton.performClick()
                }

                healthDataMap = snapshot.child("healthIndexesWithTimestamp").value as? Map<String, Any> ?: emptyMap()
                healthChartHelper.setHealthData(healthDataMap)

                val (healthValue, timestamp) = healthChartHelper.parseLatestHealthData(snapshot)
                healthChartHelper.updateHealthStatusViews(healthValue, timestamp)
                albumHelper.updateAlbumData(snapshot)
                healthChartHelper.setHealthData(healthDataMap)



                careHelper.updateCareInstructions(snapshot)
                describeHelper.setDescriptionFields(snapshot)

                val minEnvHumid = (snapshot.child("min_env_humid").getValue(Int::class.java) ?: Config.UNACHIEVEABLE_DEFAULT_VALUE)
                val maxEnvHumid = (snapshot.child("max_env_humid").getValue(Int::class.java) ?: Config.UNACHIEVEABLE_DEFAULT_VALUE)
                val minTemp = (snapshot.child("min_temp").getValue(Int::class.java) ?: Config.UNACHIEVEABLE_DEFAULT_VALUE)
                val maxTemp = (snapshot.child("max_temp").getValue(Int::class.java) ?: Config.UNACHIEVEABLE_DEFAULT_VALUE)
                val minSoilMoist = (snapshot.child("min_soil_moist").getValue(Int::class.java) ?: Config.UNACHIEVEABLE_DEFAULT_VALUE)
                val maxSoilMoist = (snapshot.child("max_soil_moist").getValue(Int::class.java) ?: Config.UNACHIEVEABLE_DEFAULT_VALUE)
                val minLightLux = (snapshot.child("min_light_lux").getValue(Int::class.java) ?: Config.UNACHIEVEABLE_DEFAULT_VALUE)
                val maxLightLux = (snapshot.child("max_light_lux").getValue(Int::class.java) ?: Config.UNACHIEVEABLE_DEFAULT_VALUE)
                idealConditionsHelper.updateConditions(minEnvHumid, maxEnvHumid, minTemp, maxTemp, minSoilMoist, maxSoilMoist, minLightLux, maxLightLux)

                if (iotId != "None") {

                    currentSensorRef = database.reference.child("Sensors").child(iotId)
                    sensorListener = object : ValueEventListener {
                        override fun onDataChange(sensorSnapshot: DataSnapshot) {
                            val humidity = sensorSnapshot.child("humidityData").getValue(Int::class.java) ?: 0
                            val temp = sensorSnapshot.child("temperatureData").getValue(Int::class.java) ?: 0
                            val soilMoisture = sensorSnapshot.child("soilMoistureData").getValue(Int::class.java) ?: 0
                            val light = sensorSnapshot.child("luxData").getValue(Int::class.java) ?: 0

                            runOnUiThread {
                                val hasWarnings = sensorDataHelper.updateSensorValuesAndCheckWarnings(
                                    humidity, minEnvHumid, maxEnvHumid,
                                    temp, minTemp, maxTemp,
                                    soilMoisture, minSoilMoist, maxSoilMoist,
                                    light, minLightLux, maxLightLux
                                )

                                sensorDataHelper.updateWarningLayout(hasWarnings)
                            }
                        }
                        override fun onCancelled(error: DatabaseError) {
                            Log.e("PlantProfileActivity", "Sensor data error: ${error.message}")
                        }
                    }
                    currentSensorRef?.addValueEventListener(sensorListener!!)
                }

                Glide.with(this@PlantProfileActivity)
                    .load(snapshot.child("image").getValue(String::class.java))
                    .apply(RequestOptions.bitmapTransform(RoundedCorners(16)))
                    .error(R.drawable.login_page_image)
                    .into(latestPlantImage)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("PlantProfileActivity", "Database error: ${error.message}")
                showToast(this@PlantProfileActivity, "Failed to load plant data")
                finish()
            }
        })
    }

    companion object {
        private const val REQUEST_REASSESS = 1
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_REASSESS && resultCode == RESULT_OK) {
            loadPlantData()
        }
    }
}

