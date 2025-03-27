package com.dama.plantpal

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.InputType
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import androidx.appcompat.app.AlertDialog
import android.view.View
import android.widget.AbsListView
import android.widget.AdapterView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.widget.ArrayAdapter
import android.widget.BaseAdapter
import android.widget.GridView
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
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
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
    private lateinit var addIotButton: TextView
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
    private lateinit var diseaseHeaderLayout: LinearLayout
    private lateinit var diseaseExpandableCard: CardView
    private lateinit var diseaseArrowIcon: ImageView
    private lateinit var diseaseDescription: TextView
    private var sensorListener: ValueEventListener? = null
    private var currentSensorRef: DatabaseReference? = null

    private lateinit var chemicalTreatment: TextView
    private lateinit var biologicalTreatment: TextView
    private lateinit var preventionTreatment: TextView
    private lateinit var similarImagesContainer: LinearLayout
    private lateinit var diseaseLearnMore: TextView
    private lateinit var diseaseViewButton: TextView
    private lateinit var sensorViewCard: CardView
    private lateinit var diseaseViewCard: CardView
    private lateinit var healthChart: LineChart
    private lateinit var lastEvaluatedText: TextView
    private lateinit var timeframeSpinner: Spinner
    private lateinit var diseaseStatusText: TextView
    private lateinit var checkDiseaseButton: TextView
    private lateinit var iotIdText: TextView
    private lateinit var removeIotButton: TextView
    private var healthDataMap: Map<String, Any> = emptyMap()
    private lateinit var reassessLauncher: ActivityResultLauncher<Intent>
    private lateinit var galleryLauncher: ActivityResultLauncher<Intent>
    private lateinit var diseaseCheckLauncher: ActivityResultLauncher<Intent>
    private lateinit var diseaseGalleryLauncher: ActivityResultLauncher<Intent>
    private lateinit var albumAdapter: PlantAlbumAdapter
    private lateinit var albumRecyclerView: RecyclerView
    private lateinit var albumHeaderLayout: LinearLayout
    private lateinit var albumExpandableCard: CardView
    private lateinit var editProfileImage: ImageView
    private lateinit var albumArrowIcon: ImageView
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
        addIotButton = findViewById(R.id.addIotButton)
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
        checkDiseaseButton = findViewById(R.id.checkDiseaseButton)
        idealLight = findViewById(R.id.idealLight)
        lightInstruction = findViewById(R.id.lightInstruction)
        soilInstruction = findViewById(R.id.soilInstruction)
        wateringInstruction = findViewById(R.id.wateringInstruction)
        careArrowIcon = findViewById(R.id.careArrowIcon)
        diseaseHeaderLayout = findViewById(R.id.diseaseHeaderLayout)
        diseaseExpandableCard = findViewById(R.id.diseaseExpandableCard)
        diseaseArrowIcon = findViewById(R.id.diseaseArrowIcon)
        diseaseDescription = findViewById(R.id.diseaseDescription)
        preventionTreatment = findViewById(R.id.diseasePrevention)
        biologicalTreatment = findViewById(R.id.biologicalTreatment)
        careExpandableCard = findViewById(R.id.careExpandableCard)
        describeContainer = findViewById(R.id.describeContainer)
        describeHeaderCard = findViewById(R.id.describeHeaderCard)
        descriptionExpandableCard = findViewById(R.id.descriptionExpandableCard)
        headerLayout = findViewById(R.id.headerLayout)
        describeArrowIcon = findViewById(R.id.describeArrowIcon)
        chemicalTreatment = findViewById(R.id.chemicalTreatment)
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
        iotIdText = findViewById(R.id.iotIdText)
        removeIotButton = findViewById(R.id.removeIotButton)
        albumHeaderLayout = findViewById(R.id.albumHeaderLayout)
        albumExpandableCard = findViewById(R.id.albumExpandableCard)
        albumArrowIcon = findViewById(R.id.albumArrowIcon)
        albumRecyclerView = findViewById(R.id.rvPlantAlbum)
        editProfileImage = findViewById(R.id.editProfileImage)
        healthChart = findViewById(R.id.healthChart)
        expansionStates = mutableMapOf(
            expandableCard.id to false,
            careExpandableCard.id to false,
            albumExpandableCard.id to false
        )
        timeframeSpinner = findViewById(R.id.timeframeSpinner)
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()
        plantName = intent.getStringExtra("PLANT_NAME") ?: "Default Plant"
        Log.d("confusuuused",plantName)
        val durations = arrayOf("2 Days", "7 Days", "14 Days", "1 Month")
        val spinner: Spinner = findViewById(R.id.timeframeSpinner)
        albumRecyclerView.layoutManager = GridLayoutManager(this, 2)
        albumAdapter = PlantAlbumAdapter(emptyList())
        albumRecyclerView.adapter = albumAdapter
        headerLayout.setOnClickListener { toggleExpandable(expandableCard, arrowIcon) }
        careHeaderLayout.setOnClickListener { toggleExpandable(careExpandableCard, careArrowIcon) }
        describeHeaderLayout.setOnClickListener { toggleExpandable(descriptionExpandableCard, describeArrowIcon) }
        albumHeaderLayout.setOnClickListener { toggleExpandable(albumExpandableCard, albumArrowIcon) }
        reAssessPlant.setOnClickListener {
            startActivity(Intent(this, AssessPlantActivity::class.java))
        }
        removeIotButton.setOnClickListener {
            showRemoveDeviceConfirmation()
        }
        editProfileImage.setOnClickListener { showImageSelectionDialog() }
        addIotButton.setOnClickListener { showAddDeviceDialog() }
        val userId = auth.currentUser?.uid
        if (userId != null) {
            Log.d("user id", userId)
        }
        diseaseCheckLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {

            }
        }

        checkDiseaseButton.setOnClickListener {
            showDiseaseCheckSourceDialog()
        }
        plantRef = database.reference.child("users").child(userId!!).child("plants").child(plantName)
        delButton.setOnClickListener {
            showDeleteConfirmationDialog()
        }
        val adapter: ArrayAdapter<String> = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            durations
        )

        diseaseGalleryLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                result.data?.data?.let { uri ->
                    val intent = Intent(this, CameraActivity::class.java).apply {
                        putExtra("galleryImageUri", uri.toString())
                        putExtra("cameraType", "disease")
                        putExtra("plantName", plantName)
                        putExtra("userId", auth.currentUser?.uid)
                    }
                    diseaseCheckLauncher.launch(intent)
                }
            }
        }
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
        diseaseHeaderLayout.setOnClickListener {
            toggleExpandable(diseaseExpandableCard, diseaseArrowIcon)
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

        galleryLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                result.data?.data?.let { uri ->
                    val intent = Intent(this, CameraActivity::class.java).apply {
                        putExtra("galleryImageUri", uri.toString())
                        putExtra("cameraType", "reassess")
                        putExtra("plantName", plantName)
                        putExtra("userId", auth.currentUser?.uid)
                    }
                    reassessLauncher.launch(intent)
                }
            }
        }

        reassessHealthIndexButton.setOnClickListener {
            showReassessmentSourceDialog()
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
            val clampedValue = if (pair.second <= 0 || pair.second < 0.01f) 0.0f else pair.second

            entries.add(Entry(index.toFloat(), clampedValue))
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
                    LimitLine(1.5f, "").apply {
                        lineColor = ContextCompat.getColor(this@PlantProfileActivity, R.color.del)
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

            val marker = CustomMarkerView(this@PlantProfileActivity, R.layout.marker)
            marker.chartView = this
            this.marker = marker


            invalidate()
        }

    }
    private fun showDeleteConfirmationDialog() {
        val darkGreen = ContextCompat.getColor(this, R.color.darkG)
        val whiteColor = ContextCompat.getColor(this, R.color.white)
        val redColor = ContextCompat.getColor(this, R.color.red)

        val title = SpannableString("DELETE PLANT").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage("Are you sure you want to permanently delete this plant? Iot device attached will be considered removed.")
            .setPositiveButton("DELETE") { _, _ ->
                handlePlantDeletion()
            }
            .setNegativeButton("CANCEL", null)
            .create()
            .apply {
                window?.setBackgroundDrawable(ColorDrawable(whiteColor))
                show()
                getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(redColor)
                getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(darkGreen)
            }
    }

    private fun handlePlantDeletion() {

        plantRef.child("IotId").get().addOnSuccessListener { snapshot ->
            val iotId = snapshot.getValue(String::class.java) ?: "None"

            if (iotId != "None") {
                val sensorUpdates = hashMapOf<String, Any>(
                    "Sensors/$iotId/connectedUser" to "None",
                    "Sensors/$iotId/connectedPlant" to "None"
                )
                database.reference.updateChildren(sensorUpdates)
            }

            plantRef.removeValue().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Plant deleted", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, HomePageActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(this, "Deletion failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showImageSelectionDialog() {
        val imageUrls = albumAdapter.getImageUrls()
        if (imageUrls.isEmpty()) {
            Toast.makeText(this, "No images available in the PlantPal album", Toast.LENGTH_SHORT).show()
            return
        }

        val darkGreen = ContextCompat.getColor(this, R.color.darkG)
        val whiteColor = ContextCompat.getColor(this, R.color.white)
        val redColor = ContextCompat.getColor(this, R.color.red)

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_image_grid, null)
        val recyclerView = dialogView.findViewById<RecyclerView>(R.id.rvDialogGrid).apply {
            layoutManager = GridLayoutManager(this@PlantProfileActivity, 3)
            adapter = ProfileImageAdapter(imageUrls)
        }

        val title = SpannableString("Select Profile Image").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setView(dialogView)
            .setPositiveButton("Confirm") { _, _ ->
                (recyclerView.adapter as? ProfileImageAdapter)?.getSelectedImage()?.let { url ->
                    updateProfileImage(url)
                }
            }
            .setNegativeButton("Cancel", null)
            .create()

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(whiteColor))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
            setTextColor(darkGreen)
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        }

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
            setTextColor(redColor)
            typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        }
    }

    private class ImageAdapter(private val imageUrls: List<String>) : BaseAdapter() {
        override fun getCount(): Int = imageUrls.size
        override fun getItem(position: Int): String = imageUrls[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val imageView = (convertView as? ImageView) ?: ImageView(parent.context).apply {
                layoutParams = AbsListView.LayoutParams(
                    AbsListView.LayoutParams.MATCH_PARENT,
                    resources.getDimensionPixelSize(R.dimen.grid_item_height)
                )
                scaleType = ImageView.ScaleType.CENTER_CROP
            }

            Glide.with(parent.context)
                .load(imageUrls[position])
                .into(imageView)

            return imageView
        }

    }
    private inner class ProfileImageAdapter(private val imageUrls: List<String>) :
        RecyclerView.Adapter<ProfileImageAdapter.ViewHolder>() {

        private var selectedPosition = -1

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivImage: ImageView = view.findViewById(R.id.ivGridImage)
            val selectionOverlay: View = view.findViewById(R.id.selectionOverlay)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.grid_item_image, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            Glide.with(this@PlantProfileActivity)
                .load(imageUrls[position])
                .apply(RequestOptions()
                    .transform(RoundedCorners(resources.getDimensionPixelSize(R.dimen.activity_vertical_margin_pos)))
                    .override(500, 500)
                )
                .into(holder.ivImage)

            holder.selectionOverlay.visibility =
                if (position == selectedPosition) View.VISIBLE else View.GONE

            holder.itemView.setOnClickListener {
                selectedPosition = holder.adapterPosition
                notifyDataSetChanged()
            }
        }

        override fun getItemCount() = imageUrls.size

        fun getSelectedImage() = imageUrls.getOrNull(selectedPosition)
    }
    private fun updateProfileImage(imageUrl: String) {
        val userId = auth.currentUser?.uid ?: return
        database.reference.child("users").child(userId).child("plants").child(plantName)
            .child("image").setValue(imageUrl)
            .addOnSuccessListener {
                Glide.with(this)
                    .load(imageUrl)
                    .into(latestPlantImage)
                Toast.makeText(this, "Profile image updated", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to update image", Toast.LENGTH_SHORT).show()
            }
    }
    private fun showReassessmentSourceDialog() {
        val darkGreen = ContextCompat.getColor(this, R.color.darkG)
        val whiteColor = ContextCompat.getColor(this, R.color.white)

        val title = SpannableString("Select Assessment Method").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setItems(arrayOf("Take New Photo", "Choose from Gallery")) { _, which ->
                when (which) {
                    0 -> launchCameraReassessment()
                    1 -> launchGalleryReassessment()
                }
            }
            .setNegativeButton("Cancel", null)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(whiteColor))
        dialog.show()
    }

    private fun launchCameraReassessment() {
        val intent = Intent(this, CameraActivity::class.java).apply {
            putExtra("cameraType", "reassess")
            putExtra("plantName", plantName)
            putExtra("userId", auth.currentUser?.uid)
        }
        reassessLauncher.launch(intent)
    }

    private fun launchGalleryReassessment() {
        val galleryIntent = Intent(Intent.ACTION_PICK).apply {
            type = "image/*"
        }
        galleryLauncher.launch(galleryIntent)
    }
    private fun showAddDeviceDialog() {
        val darkGreen = ContextCompat.getColor(this, R.color.darkG)
        val redColor = ContextCompat.getColor(this, R.color.red)
        val whiteColor = ContextCompat.getColor(this, R.color.white)

        val inputLayout = com.google.android.material.textfield.TextInputLayout(this).apply {
            hint = "Device ID"
            boxBackgroundMode = com.google.android.material.textfield.TextInputLayout.BOX_BACKGROUND_OUTLINE
            setHintTextColor(ColorStateList.valueOf(darkGreen))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val inputField = com.google.android.material.textfield.TextInputEditText(this).apply {
            setTextColor(darkGreen)
            typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            inputType = InputType.TYPE_CLASS_NUMBER
            setPadding(32.dpToPx(), 16.dpToPx(), 32.dpToPx(), 16.dpToPx())
        }

        inputLayout.addView(inputField)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32.dpToPx(), 16.dpToPx(), 32.dpToPx(), 16.dpToPx())
            addView(inputLayout)
        }

        val title = SpannableString("CONNECT IOT DEVICE").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setView(container)
            .setPositiveButton("ADD") { dialogInterface, _ ->
                val iotId = inputField.text.toString().trim()
                if (iotId.isNotEmpty()) {
                    handleDeviceConnection(iotId)
                }
                dialogInterface.dismiss()
            }
            .setNegativeButton("CANCEL", null)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(whiteColor))
        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
            setTextColor(darkGreen)
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        }
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
            setTextColor(redColor)
            typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        }
    }
    private fun handleDeviceConnection(iotId: String) {
        val sensorRef = database.reference.child("Sensors").child(iotId)
        val userId = auth.currentUser?.uid ?: return

        sensorRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    Toast.makeText(this@PlantProfileActivity, "Device not found", Toast.LENGTH_SHORT).show()
                    return
                }

                val previousUser = snapshot.child("connectedUser").getValue(String::class.java)
                val previousPlant = snapshot.child("connectedPlant").getValue(String::class.java)

                if (!previousPlant.isNullOrEmpty() && previousPlant != "None") {
                    showDeviceReassignmentDialog(iotId, userId, previousUser, previousPlant)
                } else {
                    proceedWithDeviceConnection(iotId, userId, null, null)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@PlantProfileActivity, "Database error", Toast.LENGTH_SHORT).show()
            }
        })
    }
    private fun showDeviceReassignmentDialog(
        iotId: String,
        newUserId: String,
        oldUserId: String?,
        oldPlantName: String?
    ) {
        val darkGreen = ContextCompat.getColor(this, R.color.darkG)
        val whiteColor = ContextCompat.getColor(this, R.color.white)
        val redColor = ContextCompat.getColor(this, R.color.red)

        val title = SpannableString("Device Already in Use").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val message = SpannableString("This device is currently connected to '$oldPlantName'. " +
                "Do you want to move it to this plant?").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Move Device") { _, _ ->
                proceedWithDeviceConnection(iotId, newUserId, oldUserId, oldPlantName)
            }
            .setNegativeButton("Cancel", null)
            .create()
            .apply {
                window?.setBackgroundDrawable(ColorDrawable(whiteColor))
                show()

                getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(darkGreen)
                getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(redColor)
            }
    }
    private fun getListOrString(snapshot: DataSnapshot, path: String): String {
        val childSnapshot = snapshot.child(path)
        return when {
            childSnapshot.value is List<*> -> {
                (childSnapshot.getValue(object : GenericTypeIndicator<List<String>>() {}) ?: emptyList())
                    .joinToString("\n") { it }
            }
            childSnapshot.value is String -> {
                "${childSnapshot.getValue(String::class.java)}"
            }
            else -> "Not available"
        }
    }
    private fun showDiseaseInfo(diagnosisSnapshot: DataSnapshot) {
        findViewById<ConstraintLayout>(R.id.diseaseContainer).visibility = View.VISIBLE

        diseaseDescription.text = getListOrString(diagnosisSnapshot, "description")
        chemicalTreatment.text = getListOrString(diagnosisSnapshot, "treatment/chemical")
        biologicalTreatment.text = getListOrString(diagnosisSnapshot, "treatment/biological")
        preventionTreatment.text = getListOrString(diagnosisSnapshot, "treatment/prevention")

    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
    private fun proceedWithDeviceConnection(
        iotId: String,
        newUserId: String,
        oldUserId: String?,
        oldPlantName: String?
    ) {
        val updates = hashMapOf<String, Any>()

        if (oldUserId != null && oldPlantName != null) {
            updates["users/$oldUserId/plants/$oldPlantName/IotId"] = "None"
        }

        updates["users/$newUserId/plants/$plantName/IotId"] = iotId
        updates["Sensors/$iotId/connectedUser"] = newUserId
        updates["Sensors/$iotId/connectedPlant"] = plantName

        database.reference.updateChildren(updates).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                loadPlantData()
                Toast.makeText(
                    this@PlantProfileActivity,
                    "Device connected successfully",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this@PlantProfileActivity,
                    "Connection failed: ${task.exception?.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    private fun showDiseaseCheckSourceDialog() {
        val darkGreen = ContextCompat.getColor(this, R.color.darkG)
        val whiteColor = ContextCompat.getColor(this, R.color.white)

        val title = SpannableString("Select Image Source").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setItems(arrayOf("Take Photo", "Choose from Gallery")) { _, which ->
                when (which) {
                    0 -> launchDiseaseCamera()
                    1 -> launchDiseaseGallery()
                }
            }
            .setNegativeButton("Cancel", null)
            .create()
            .apply {
                window?.setBackgroundDrawable(ColorDrawable(whiteColor))
                show()
            }
    }

    private fun launchDiseaseCamera() {
        val intent = Intent(this, CameraActivity::class.java).apply {
            putExtra("cameraType", "disease")
            putExtra("plantName", plantName)
            putExtra("userId", auth.currentUser?.uid)
        }
        diseaseCheckLauncher.launch(intent)
    }

    private fun launchDiseaseGallery() {
        val galleryIntent = Intent(Intent.ACTION_PICK).apply {
            type = "image/*"
        }
        diseaseGalleryLauncher.launch(galleryIntent)
    }
    private fun checkAndConnectIotDevice(iotId: String) {
        val sensorRef = database.reference.child("Sensors").child(iotId)
        sensorRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    plantRef.child("IotId").setValue(iotId)
                        .addOnSuccessListener { loadPlantData() }
                } else {
                    Toast.makeText(this@PlantProfileActivity, "Device not found", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@PlantProfileActivity, "Database error", Toast.LENGTH_SHORT).show()
            }
        })
    }


    private fun showRemoveDeviceConfirmation() {

        val darkGreen = ContextCompat.getColor(this, R.color.darkG)
        val redColor = ContextCompat.getColor(this, R.color.red)
        val whiteColor = ContextCompat.getColor(this, R.color.white)

        val title = SpannableString("REMOVE IOT DEVICE").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val message = SpannableString("Are you sure you want to remove this IoT device?").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("REMOVE") { _, _ -> removeIotDevice() }
            .setNegativeButton("CANCEL", null)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(whiteColor))

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
            setTextColor(redColor)
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        }

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
            setTextColor(darkGreen)
            typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        }
    }
    private fun daysBetween(date1: Date, date2: Date): Int {
        val diff = date2.time - date1.time
        return TimeUnit.MILLISECONDS.toDays(diff).toInt()
    }
    private fun removeIotDevice() {
        plantRef.child("IotId").get().addOnSuccessListener { snapshot ->
            val currentIotId = snapshot.getValue(String::class.java) ?: "None"

            if (currentIotId != "None") {
                val updates = hashMapOf<String, Any>(
                    "users/${auth.uid}/plants/$plantName/IotId" to "None",
                    "Sensors/$currentIotId/connectedUser" to "None",
                    "Sensors/$currentIotId/connectedPlant" to "None"
                )

                database.reference.updateChildren(updates).addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(this, "Device removed", Toast.LENGTH_SHORT).show()
                        loadPlantData()
                    } else {
                        Toast.makeText(this, "Failed to update sensor", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    private fun loadPlantData() {
        val userId = auth.currentUser?.uid ?: return finish()
        val plantRef = database.reference.child("users").child(userId).child("plants").child(plantName)

        plantRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    finish()
                    return
                }
                val diagnosisSnapshot = snapshot.child("diagnosis")
                if (diagnosisSnapshot.exists()) {
                    showDiseaseInfo(diagnosisSnapshot)
                    diseaseHeaderLayout.visibility = View.VISIBLE
                } else {
                    diseaseHeaderLayout.visibility = View.GONE
                    diseaseExpandableCard.visibility = View.GONE
                }

                plantNickname.text = plantName.capitalizeEachWord()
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
                    sensorViewButton.background = ContextCompat.getDrawable(this@PlantProfileActivity, R.drawable.light_button)
                    sensorViewButton.setTextColor(ContextCompat.getColor(this@PlantProfileActivity, R.color.darkG))
                    sensorViewCard.visibility = View.GONE
                    diseaseViewCard.visibility = View.VISIBLE
                    diseaseViewButton.background = ContextCompat.getDrawable(this@PlantProfileActivity, R.drawable.dark_button)
                    diseaseViewButton.setTextColor(ContextCompat.getColor(this@PlantProfileActivity, android.R.color.white))
                } else {
                    sensorViewButton.isEnabled = true
                    sensorViewButton.alpha = 1f
                    sensorViewButton.background = ContextCompat.getDrawable(this@PlantProfileActivity, R.drawable.dark_button)
                    sensorViewButton.setTextColor(ContextCompat.getColor(this@PlantProfileActivity, android.R.color.white))
                    sensorViewButton.performClick()
                }

                healthDataMap = snapshot.child("healthIndexesWithTimestamp").value as? Map<String, Any> ?: emptyMap()
                displayHealthChart(healthDataMap, 2)

                val latestHealthIndex = snapshot.child("latestHealthIndex").value as? Map<String, Any>
                val healthValue = latestHealthIndex?.get("value")?.toString()?.toFloatOrNull()
                val timestamp = latestHealthIndex?.get("timestamp") as? String

                val hasHealthData = latestHealthIndex?.containsKey("value") == true &&
                        latestHealthIndex?.containsKey("timestamp") == true

                val formattedDate = if (hasHealthData) {
                    timestamp?.let {
                        try {
                            val dateFormat = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault())
                            val date = dateFormat.parse(it)
                            SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(date)
                        } catch (e: Exception) {
                            "--"
                        }
                    } ?: "--"
                } else {
                    "Not available"
                }

                val albumContainer = findViewById<ConstraintLayout>(R.id.albumContainer)
                val params = albumContainer.layoutParams as ConstraintLayout.LayoutParams

                if (diseaseHeaderLayout.visibility == View.GONE) {
                    params.topMargin = resources.getDimensionPixelSize(R.dimen.activity_vertical_margin_neg)
                } else {
                    params.topMargin = resources.getDimensionPixelSize(R.dimen.activity_vertical_margin_pos)
                }

                albumContainer.layoutParams = params
                val albumEntries = mutableListOf<Pair<String, String>>()
                snapshot.child("imageGallery").children.forEach { albumSnapshot ->
                    val url = albumSnapshot.child("url").getValue(String::class.java)
                    val timestamp = albumSnapshot.child("timestamp").getValue(String::class.java)
                    if (url != null && timestamp != null) {
                        albumEntries.add(Pair(url, timestamp))
                    }
                }

                albumEntries.sortWith { pair1, pair2 ->
                    val dateFormat = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault())
                    val date1 = dateFormat.parse(pair1.second) ?: Date(0)
                    val date2 = dateFormat.parse(pair2.second) ?: Date(0)
                    date2.compareTo(date1)
                }

                albumAdapter = PlantAlbumAdapter(albumEntries)
                albumRecyclerView.adapter = albumAdapter

                if (albumEntries.isNotEmpty()) {
                    albumHeaderLayout.visibility = View.VISIBLE
                    albumExpandableCard.visibility = if (expansionStates[albumExpandableCard.id] == true) View.VISIBLE else View.GONE
                } else {
                    albumHeaderLayout.visibility = View.GONE
                    albumExpandableCard.visibility = View.GONE
                }
                lastEvaluatedText.text = "Last evaluated: $formattedDate"
                setDiseaseStatus(healthValue)
                if (healthValue != null) {
                    findViewById<TextView>(R.id.diseaseWarning).visibility = if (healthValue < 1f) View.VISIBLE else View.GONE
                }

                wateringInstruction.text = getStringOrJoinList(snapshot, "best_watering", "Not available")
                soilInstruction.text = getStringOrJoinList(snapshot, "best_soil_type", "Not available")
                lightInstruction.text = getStringOrJoinList(snapshot, "best_light_condition", "Not available")
                propInstruction.text = getStringOrJoinList(snapshot, "propagation_methods", "Not available").capitalizeEachWord()

                block.text = getStringOrJoinList(snapshot, "description", "Description not available")
                commonNames.text = getStringOrJoinList(snapshot, "commonNames", "No common names").capitalizeEachWord()
                synonym.text = getStringOrJoinList(snapshot, "synonyms", "No synonyms")
                commonUses.text = getStringOrJoinList(snapshot, "common_uses", "No common uses")
                culturalSignificance.text = getStringOrJoinList(snapshot, "cultural_significance", "No cultural info")
                toxicity.text = getStringOrJoinList(snapshot, "toxicity", "No toxicity info")
                edibleParts.text = getStringOrJoinList(snapshot, "edible_parts", "No edible parts").capitalizeEachWord()

                val taxonomyData = snapshot.child("taxonomy").getValue(object : GenericTypeIndicator<Map<String, Any>>() {})
                taxonomy.text = taxonomyData?.let {
                    """
    Class: ${getStringValue(it["class"])}
    Genus: ${getStringValue(it["genus"])}
    Family: ${getStringValue(it["family"])}
    Order: ${getStringValue(it["order"])}
    Phylum: ${getStringValue(it["phylum"])}
    Kingdom: ${getStringValue(it["kingdom"])}
    """.trimIndent()
                } ?: "Taxonomy data not available"

                val minEnvHumid = (snapshot.child("min_env_humid").getValue(Int::class.java) ?: 157634525)
                val maxEnvHumid = (snapshot.child("max_env_humid").getValue(Int::class.java) ?: 157634525)
                val minTemp = (snapshot.child("min_temp").getValue(Int::class.java) ?: 157634525)
                val maxTemp = (snapshot.child("max_temp").getValue(Int::class.java) ?: 157634525)
                val minSoilMoist = (snapshot.child("min_soil_moist").getValue(Int::class.java) ?: 157634525)
                val maxSoilMoist = (snapshot.child("max_soil_moist").getValue(Int::class.java) ?: 157634525)
                val minLightLux = (snapshot.child("min_light_lux").getValue(Int::class.java) ?: 157634525)
                val maxLightLux = (snapshot.child("max_light_lux").getValue(Int::class.java) ?: 157634525)

                idealHumidity.text = if (minEnvHumid == 157634525|| maxEnvHumid == 157634525)
                    "Not Available"
                else
                    "$minEnvHumid% - $maxEnvHumid%"

                idealTemp.text = if (minTemp == 157634525 || maxTemp == 157634525)
                    "Not Available"
                else
                    "$minTemp°C - $maxTemp°C"

                idealSoilMoisture.text = if (minSoilMoist == 157634525 || maxSoilMoist == 157634525)
                    "Not Available"
                else
                    "$minSoilMoist% - $maxSoilMoist%"

                idealLight.text = if (minLightLux == 157634525|| maxLightLux == 157634525)
                    "Not Available"
                else
                    "$minLightLux - $maxLightLux lux"

                if (iotId != "None") {

                    currentSensorRef = database.reference.child("Sensors").child(iotId)
                    sensorListener = object : ValueEventListener {
                        override fun onDataChange(sensorSnapshot: DataSnapshot) {
                            val humidity = sensorSnapshot.child("humidityData").getValue(Int::class.java) ?: 0
                            val temp = sensorSnapshot.child("temperatureData").getValue(Int::class.java) ?: 0
                            val soilMoisture = sensorSnapshot.child("soilMoistureData").getValue(Int::class.java) ?: 0
                            val light = sensorSnapshot.child("luxData").getValue(Int::class.java) ?: 0

                            runOnUiThread {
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
                Toast.makeText(this@PlantProfileActivity, "Failed to load plant data", Toast.LENGTH_SHORT).show()
                finish()
            }
        })
    }
    companion object {
        private const val REQUEST_REASSESS = 1
    }
    class PlantAlbumAdapter(private val images: List<Pair<String, String>>) :
        RecyclerView.Adapter<PlantAlbumAdapter.AlbumViewHolder>() {

        class AlbumViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivImage: ImageView = view.findViewById(R.id.ivAlbumImage)
            val tvDate: TextView = view.findViewById(R.id.tvImageDate)
        }
        fun getImageUrls(): List<String> {
            return images.map { it.first }
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlbumViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.album_image, parent, false)
            return AlbumViewHolder(view)
        }

        override fun onBindViewHolder(holder: AlbumViewHolder, position: Int) {
            val (imageUrl, timestamp) = images[position]

            val formattedDate = try {
                val parser = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault())
                val formatter = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
                formatter.format(parser.parse(timestamp) ?: timestamp)
            } catch (e: Exception) {
                timestamp
            }

            holder.tvDate.text = formattedDate

            Glide.with(holder.itemView.context)
                .load(imageUrl)
                .apply(RequestOptions().centerCrop())
                .into(holder.ivImage)
        }

        override fun getItemCount() = images.size
    }

    private fun setDiseaseStatus(healthValue: Float?) {
        val (status, color) = when {
            healthValue == null -> Pair("Status: Not available", R.color.gray)
            healthValue < 1f -> Pair("Unhealthy", R.color.del)
            healthValue in 1f..1.5f -> Pair("Stressed", R.color.orange)
            else -> Pair("Healthy", R.color.darkG)
        }

        diseaseStatusText.text = status
        diseaseStatusText.setTextColor(ContextCompat.getColor(this, color))
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_REASSESS && resultCode == RESULT_OK) {
            loadPlantData()
        }
    }
    private fun updateSensorDisplay(box: CardView, statusText: TextView, currentValue: Int, min: Int, max: Int): Boolean {
        val isDataUnavailable = (min == 157634525 || max == 157634525)

        if (isDataUnavailable) {
            box.background = ContextCompat.getDrawable(this, R.drawable.darkgreen)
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
    private fun getStringOrJoinList(snapshot: DataSnapshot, field: String, default: String): String {
        val value = snapshot.child(field).value
        return when (value) {
            is String -> value.ifEmpty { default }
            is List<*> -> value.joinToString(", ").ifEmpty { default }
            else -> default
        }
    }

    private fun getStringValue(value: Any?): String {
        return when (value) {
            is String -> value
            is List<*> -> value.joinToString(", ")
            else -> "N/A"
        }
    }
    private fun String.capitalizeEachWord(): String {
        return this.split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }
}

