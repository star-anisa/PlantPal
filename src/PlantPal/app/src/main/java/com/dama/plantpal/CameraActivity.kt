package com.dama.plantpal

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.dama.plantpal.PlantApiService.uploadImageToS3
import com.dama.plantpal.databinding.CameraBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraActivity : AppCompatActivity() {

    private lateinit var viewBinding: CameraBinding
    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var loadingScreen: View
    private lateinit var loadingSpinner: ImageView
    private lateinit var loadingText: TextView
    private var currentPhotoPath: String? = null

    private val activityResultLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        var allGranted = true
        permissions.entries.forEach {
            if (!it.value) allGranted = false
        }
        if (allGranted) {
            if (isGalleryImageFlow()) {
                processGalleryImage()
            } else {
                startCamera()
            }
        } else {
            Toast.makeText(this, "Permissions required", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewBinding = CameraBinding.inflate(layoutInflater)
        setContentView(viewBinding.root)

        initializeLoadingScreen()
        setupCameraOrGalleryFlow()

        viewBinding.imageCaptureButton.setOnClickListener { takePhoto() }
        cameraExecutor = Executors.newSingleThreadExecutor()
    }

    private fun initializeLoadingScreen() {
        loadingScreen = findViewById(R.id.loadingScreen)
        loadingSpinner = findViewById(R.id.loadingSpinner)
        loadingText = findViewById(R.id.loadingScreenPlaceHolder)

        Glide.with(this)
            .asGif()
            .load(R.drawable.loading_spinner)
            .into(loadingSpinner)
    }

    private fun setupCameraOrGalleryFlow() {
        if (isGalleryImageFlow()) {
            handleGalleryImageFlow()
        } else {
            handleCameraFlow()
        }
    }

    private fun isGalleryImageFlow() = intent.hasExtra("galleryImageUri")

    private fun handleGalleryImageFlow() {
        viewBinding.viewFinder.visibility = View.GONE
        viewBinding.imageCaptureButton.visibility = View.GONE
        processGalleryImage()
    }

    private fun handleCameraFlow() {
        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissions()
        }
    }

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return
        showLoading(true, "Capturing image...")

        val photoFile = createImageFile().also { file ->
            currentPhotoPath = file.absolutePath
        }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    showLoading(false)
                    showError("Capture failed")
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    currentPhotoPath?.let { path ->
                        val imageUri = Uri.fromFile(File(path))
                        val bitmap = BitmapFactory.decodeFile(path)
                        val isNewPlant = intent.hasExtra("nickname")

                        if (isNewPlant) {
                            processAndLaunchAssessment(bitmap, imageUri.toString())
                        } else {
                            showAddToAlbumDialog(imageUri.toString()) { addSelected ->
                                if (addSelected) {
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        addImageToFirebaseAlbum(imageUri)
                                    }
                                }
                                processAndLaunchAssessment(bitmap, imageUri.toString())
                            }
                        }
                    }
                    }

            }
        )
    }

private fun showAddToAlbumDialog(imageUri: String, decisionCallback: (Boolean) -> Unit) {
    val darkGreen = ContextCompat.getColor(this, R.color.darkG)
    val redColor = ContextCompat.getColor(this, R.color.del)
    val whiteColor = ContextCompat.getColor(this, R.color.white)

    val title = SpannableString("Add to PlantPal Album").apply {
        setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    MaterialAlertDialogBuilder(this).apply {
        setTitle(title)
        setMessage("Would you like to add this photo to your plant's digital album?")
        setPositiveButton("Add") { _, _ ->
            decisionCallback(true)
        }
        setNegativeButton("Cancel") { _, _ ->
            decisionCallback(false)
        }
        create().apply {
            window?.setBackgroundDrawable(ColorDrawable(whiteColor))
            show()

            getButton(AlertDialog.BUTTON_POSITIVE).apply {
                setTextColor(darkGreen)
                typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            }
            getButton(AlertDialog.BUTTON_NEGATIVE).apply {
                setTextColor(redColor)
                typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            }

            findViewById<TextView>(android.R.id.message)?.apply {
                setTextColor(darkGreen)
                typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            }
        }
    }
}

    private fun processGalleryImage() {
        showLoading(true, "Processing image...")
        intent.getStringExtra("galleryImageUri")?.let { uriString ->
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val uri = Uri.parse(uriString)
                    val bitmap = loadBitmapFromUri(uri)
                    bitmap?.let {
                        withContext(Dispatchers.Main) {
                            showAddToAlbumDialog(uriString) { addSelected ->
                                if (addSelected) {
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        addImageToFirebaseAlbum(uri)
                                    }
                                }
                                processAndLaunchAssessment(it, uriString)
                            }
                        }
                    } ?: run {
                        showError("Failed to load image")
                    }
                } catch (e: Exception) {
                    handleProcessingError(e)
                }
            }
        }
    }

    private fun createImageFile(): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile(
            "JPEG_${timestamp}_",
            ".jpg",
            storageDir
        ).apply { deleteOnExit() }
    }

    private fun processAndLaunchAssessment(bitmap: Bitmap, imageUri: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                when (intent.getStringExtra("cameraType")) {
                    "disease" -> {
                        withContext(Dispatchers.Main) {
                            launchDiseaseAssessment(imageUri)
                        }
                    }
                    else -> {
                        val contrastedBitmap = applyContrastStretch(bitmap)
                        val pixelData = extractPixelData(contrastedBitmap)
                        val variValue = calculateVARI(pixelData)

                        withContext(Dispatchers.Main) {
                            if (intent.getStringExtra("cameraType") == "reassess") {
                                handleReassessment(variValue.toString(), imageUri)
                            } else {
                                launchAssessmentActivity(imageUri, variValue.toString())
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                handleProcessingError(e)
            }
        }
    }

    private fun launchDiseaseAssessment(imageUri: String) {
        Intent(this, DiseaseAssessmentActivity::class.java).apply {
            putExtra("IMAGE_URI", imageUri)
            putExtra("plantName", intent.getStringExtra("plantName"))
            val userId = intent.getStringExtra("userId") ?: ""
            putExtra("userId", userId)
            startActivity(this)
        }
        finish()
    }
    private fun handleReassessment(variValue: String, imageUri: String) {
        val userId = intent.getStringExtra("userId") ?: run {
            showLoading(false)
            Toast.makeText(this, "User ID missing", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val plantName = intent.getStringExtra("plantName") ?: run {
            showLoading(false)
            Toast.makeText(this, "Plant name missing", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val currentDate = SimpleDateFormat("dd-MM-yyyy-HH:mm", Locale.ROOT).format(Date())


        val updates = hashMapOf<String, Any>(
            "healthIndexesWithTimestamp/$currentDate" to variValue,
            "latestHealthIndex" to mapOf(
                "value" to variValue,
                "timestamp" to currentDate,
                "image" to imageUri
            )
        )

        showLoading(true, "Updating health data...")

        FirebaseDatabase.getInstance().reference
            .child("users")
            .child(userId)
            .child("plants")
            .child(plantName)
            .updateChildren(updates)
            .addOnCompleteListener { task ->
                showLoading(false)
                if (task.isSuccessful) {
                    Toast.makeText(this, "Health data updated!", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK)
                } else {
                    Toast.makeText(this, "Update failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_CANCELED)
                }
                finish()
            }
    }

    private fun launchAssessmentActivity(imageUri: String, variValue: String) {
        Intent(this, AssessPlantActivity::class.java).apply {
            putExtra("pendingIotUserId", intent.getStringExtra("pendingIotUserId"))
            putExtra("pendingIotPlant", intent.getStringExtra("pendingIotPlant"))
            putExtra("IMAGE_URI", imageUri)
            putExtra("VARI_VALUE", variValue)
            putExtra("nickname", intent.getStringExtra("nickname"))
            putExtra("userId", intent.getStringExtra("userId"))
            putExtra("IotId", intent.getStringExtra("IotId"))
            putExtra("type", intent.getStringExtra("type"))
            startActivity(this)
        }
        showLoading(false)
        finish()
    }

    private fun loadBitmapFromUri(uri: Uri): Bitmap? {
        return try {
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(viewBinding.viewFinder.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder().build()

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
            } catch(exc: Exception) {
                Log.e(TAG, "Camera binding failed", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestPermissions() {
        activityResultLauncher.launch(REQUIRED_PERMISSIONS)
    }

    private fun showLoading(show: Boolean, message: String = "Processing...") {
        runOnUiThread {
            loadingText.text = message
            loadingScreen.visibility = if (show) View.VISIBLE else View.GONE
            viewBinding.imageCaptureButton.isEnabled = !show
        }
    }


    private fun addImageToFirebaseAlbum(localUri: Uri) {
        val userId = intent.getStringExtra("userId") ?: return
        val plantName = intent.getStringExtra("plantName") ?: return
        val nickname = plantName

        showLoading(true, "Uploading to Cloud...")

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val s3Url = uploadImageToS3(
                    contentResolver = contentResolver,
                    uri = localUri,
                    userId = userId,
                    nickname = nickname
                ) ?: throw Exception("S3 upload failed")

                val timestamp = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault()).format(Date())

                FirebaseDatabase.getInstance().reference
                    .child("users").child(userId)
                    .child("plants").child(plantName)
                    .child("imageGallery").push()
                    .setValue(hashMapOf(
                        "timestamp" to timestamp,
                        "url" to s3Url
                    ))
                    .await()

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@CameraActivity, "Added to album!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@CameraActivity, "Upload failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                withContext(Dispatchers.Main) {
                    showLoading(false)
                }
            }
        }
    }

    private fun showError(message: String) {
        runOnUiThread {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun handleProcessingError(e: Exception) {
        Log.e(TAG, "Processing error: ${e.message}", e)
        showError(e.message ?: "Unknown error occurred")
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    companion object {
        private const val TAG = "PlantPalCamera"
        private val REQUIRED_PERMISSIONS = mutableListOf(
            Manifest.permission.CAMERA
        ).apply {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }
}