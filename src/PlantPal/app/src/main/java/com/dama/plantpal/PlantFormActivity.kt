package com.dama.plantpal

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.view.View
import android.widget.*
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class PlantFormActivity : AppCompatActivity() {
    private lateinit var database: DatabaseReference
    private lateinit var auth: FirebaseAuth
    private val CAMERA_REQUEST = 100
    private val GALLERY_REQUEST = 200
    private val PERMISSION_REQUEST_CODE = 300
    private var currentNickname = ""
    private var currentIotId = ""
    private var currentType = ""
    private var userIdToSend = ""
    private var pendingIotUpdateUserId: String? = null
    private var pendingIotUpdatePlant: String? = null
    private lateinit var galleryLauncher: ActivityResultLauncher<Intent>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plant_form)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance().reference

        val iotRadioGroup = findViewById<RadioGroup>(R.id.radioGroup2)
        val iotIdInput = findViewById<EditText>(R.id.editIotId)
        val nicknameInput = findViewById<EditText>(R.id.editNickname)
        val indoorRadio = findViewById<RadioButton>(R.id.radio_indoor)
        val outdoorRadio = findViewById<RadioButton>(R.id.radio_outdoor)
        val registerButton = findViewById<TextView>(R.id.registerButton)
        val backButton = findViewById<ImageView>(R.id.backButton)

        iotRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.radio_yes -> {
                    iotIdInput.visibility = View.VISIBLE
                    iotIdInput.text?.clear()
                }
                R.id.radio_no -> {
                    iotIdInput.visibility = View.GONE
                    iotIdInput.text?.clear()
                }
            }
        }

        backButton.setOnClickListener {
            finish()
        }

        registerButton.setOnClickListener {
            val nickname = nicknameInput.text.toString().trim()
            val isIndoor = when {
                indoorRadio.isChecked -> "Indoor"
                outdoorRadio.isChecked -> "Outdoor"
                else -> ""
            }
            val iotChecked = iotRadioGroup.checkedRadioButtonId
            val iotId = if (iotChecked == R.id.radio_yes) iotIdInput.text.toString().trim() else "None"

            if (validateInputs(nickname, isIndoor, iotChecked, iotId)) {
                checkFirebaseAndProceed(nickname, iotId, isIndoor)
            }
        }

        galleryLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                result.data?.data?.let { uri ->
                    val intent = Intent(this, CameraActivity::class.java).apply {
                        putExtra("galleryImageUri", uri.toString())
                        putExtra("assessmentType", "reassess")
                        putExtra("nickname", currentNickname)
                        putExtra("userId", auth.currentUser?.uid)
                    }
                    startActivity(intent)

                }
            }
        }
    }

    private fun validateInputs(
        nickname: String,
        isIndoor: String,
        iotChecked: Int,
        iotId: String
    ): Boolean {
        return when {
            nickname.isEmpty() -> {
                showToast(this, "Please enter a nickname")
                false
            }
            isIndoor.isEmpty() -> {
                showToast(this, "Please select indoor/outdoor")
                false
            }
            iotChecked == -1 -> {
                showToast(this, "Please select IoT connection")
                false
            }
            (iotChecked == R.id.radio_yes && iotId.isEmpty()) -> {
                showToast(this, "Please enter IoT device ID")
                false
            }
            else -> true
        }
    }

    private fun checkFirebaseAndProceed(nickname: String, iotId: String, type: String) {
        val userId = auth.currentUser?.uid ?: run {
            showToast(this, "User not authenticated")
            return
        }

        database.child("users").child(userId).child("plants").child(nickname)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        showToast(this@PlantFormActivity, "Plant nickname already exists")
                    } else {
                        currentNickname = nickname
                        currentIotId = iotId
                        currentType = type
                        userIdToSend = userId

                        if (iotId != "None") {
                            checkIotIdAcrossAllUsers(iotId)
                        } else {
                            proceedWithImagePick()
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    showToast(this@PlantFormActivity, "Database error: ${error.message}")
                }
            })
    }
    private fun checkIotIdAcrossAllUsers(iotId: String) {
        database.child("users").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(usersSnapshot: DataSnapshot) {
                var conflictFound = false
                var existingUserId = ""
                var existingPlantName = ""

                usersSnapshot.children.forEach { userSnapshot ->
                    userSnapshot.child("plants").children.forEach { plantSnapshot ->
                        plantSnapshot.child("IotId").getValue(String::class.java)?.let { existingIotId ->
                            if (existingIotId == iotId) {
                                existingUserId = userSnapshot.key ?: ""
                                existingPlantName = plantSnapshot.key ?: ""
                                conflictFound = true
                                return@forEach
                            }
                        }
                    }
                    if (conflictFound) return@forEach
                }

                if (conflictFound) {
                    showIotConflictDialog(existingUserId, existingPlantName)
                } else {
                    proceedWithImagePick()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                showToast(this@PlantFormActivity, "Database error: ${error.message}")
            }
        })
    }

    private fun showIotConflictDialog(existingUserId: String, existingPlantName: String) {
        val darkGreen = ContextCompat.getColor(this, R.color.darkG)
        val redColor = ContextCompat.getColor(this, R.color.red)

        val title = SpannableString("IoT ID Conflict").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val message = SpannableString("This IoT ID is already used by ${existingPlantName.capitalizeEachWord()}. Move it to this plant?").apply {
            setSpan(ForegroundColorSpan(Color.DKGRAY), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Move") { _, _ ->
                pendingIotUpdateUserId = existingUserId
                pendingIotUpdatePlant = existingPlantName
                proceedWithImagePick()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .create().apply {
                window?.setBackgroundDrawable(ColorDrawable(Color.WHITE))
                show()
                getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(darkGreen)
                getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(redColor)
            }
    }
//    private fun updateExistingIotAssignment(existingUserId: String, existingPlantName: String) {
//        val updates = hashMapOf<String, Any>(
//            "users/$existingUserId/plants/$existingPlantName/IotId" to "None"
//        )
//
//        database.updateChildren(updates).addOnCompleteListener { task ->
//            if (task.isSuccessful) {
//                proceedWithImagePick()
//            } else {
//                showToast(this, "Failed to update existing IoT assignment: ${task.exception?.message}")
//            }
//        }
//    }
    private fun proceedWithImagePick() {
        if (checkPermissions()) {
            showImagePickDialog()
        } else {
            requestPermissions()
        }
    }

    private fun checkPermissions(): Boolean {
        val requiredPermissions = mutableListOf<String>().apply {
            if (ContextCompat.checkSelfPermission(
                    this@PlantFormActivity,
                    Manifest.permission.CAMERA
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.CAMERA)
            }

            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                if (ContextCompat.checkSelfPermission(
                        this@PlantFormActivity,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
                if (ContextCompat.checkSelfPermission(
                        this@PlantFormActivity,
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    add(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
            }
        }
        return requiredPermissions.isEmpty()
    }

    private fun requestPermissions() {
        val permissionsToRequest = mutableListOf<String>().apply {
            if (ContextCompat.checkSelfPermission(
                    this@PlantFormActivity,
                    Manifest.permission.CAMERA
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.CAMERA)
            }

            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                if (ContextCompat.checkSelfPermission(
                        this@PlantFormActivity,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
                if (ContextCompat.checkSelfPermission(
                        this@PlantFormActivity,
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    add(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
            }
        }.toTypedArray()

        ActivityCompat.requestPermissions(
            this,
            permissionsToRequest,
            PERMISSION_REQUEST_CODE
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                showImagePickDialog()
            } else {
                showToast(this,"Permissions required to continue")
            }
        }
    }

    private fun showImagePickDialog() {
        val darkGreen = ContextCompat.getColor(this, R.color.darkG)
        val redColor = ContextCompat.getColor(this, R.color.red) // Add this to colors.xml

        val title = SpannableString("ADD PLANT PHOTO").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val items = resources.getStringArray(R.array.image_pick_options).map { original ->
            SpannableString(original).apply {
                setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }.toTypedArray()

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> openCamera()
                    1 -> openGallery()
                }
            }
            .setNegativeButton(R.string.cancel) { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(ContextCompat.getColor(this, R.color.white)))

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.let { button ->
            button.setTextColor(redColor)
            button.typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        }
    }
    private fun openCamera() {
        Intent(this, CameraActivity::class.java).apply {
            putExtra("pendingIotUserId", pendingIotUpdateUserId)
            putExtra("pendingIotPlant", pendingIotUpdatePlant)
            putExtra("nickname", currentNickname)
            putExtra("userId", userIdToSend)
            putExtra("IotId", currentIotId)
            putExtra("type", currentType)
            putExtra("assessmentType", "identification")
            startActivityForResult(this, CAMERA_REQUEST)
        }
        finish()
    }

    private fun openGallery() {
        Intent(Intent.ACTION_PICK).apply {
            putExtra("pendingIotUserId", pendingIotUpdateUserId)
            putExtra("pendingIotPlant", pendingIotUpdatePlant)
            type = "image/*"
            startActivityForResult(this, GALLERY_REQUEST)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK) {
            when (requestCode) {
                GALLERY_REQUEST -> handleGalleryResult(data)
                CAMERA_REQUEST -> finish()
            }
        }
        if (resultCode == RESULT_CANCELED) {
            pendingIotUpdateUserId = null
            pendingIotUpdatePlant = null
        }
    }



    private fun handleGalleryResult(data: Intent?) {
        data?.data?.let { uri ->
            val galleryIntent = Intent(this, CameraActivity::class.java).apply {
                putExtra("pendingIotUserId", pendingIotUpdateUserId)
                putExtra("pendingIotPlant", pendingIotUpdatePlant)
                putExtra("galleryImageUri", uri.toString())
                putExtra("nickname", currentNickname)
                putExtra("userId", userIdToSend)
                putExtra("IotId", currentIotId)
                putExtra("type", currentType)
                putExtra("assessmentType", "identification")
                startActivity(this)
            }
            galleryLauncher.launch(galleryIntent)
            finish()
        }
    }
}