package com.dama.plantpal

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.ImageCapture
import androidx.core.content.ContextCompat
import com.dama.plantpal.databinding.CameraBinding
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.core.Preview
import androidx.camera.core.CameraSelector
import android.util.Log
import android.view.View
import androidx.camera.core.ImageCaptureException
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.dama.plantpal.databinding.CameraBinding
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraActivity : AppCompatActivity() {
    private lateinit var viewBinding: CameraBinding
    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var capturedImageUri: Uri

    private lateinit var loadingScreen: View
    private lateinit var loadingSpinner: ImageView
    private lateinit var loadingText: TextView
    private val activityResultLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions())
        { permissions ->
            var permissionGranted = true
            permissions.entries.forEach {
                if (it.key in REQUIRED_PERMISSIONS && !it.value)
                    permissionGranted = false
            }
            if (!permissionGranted) {
                Toast.makeText(baseContext,
                    "Permission request denied",
                    Toast.LENGTH_SHORT).show()
            } else {
                startCamera()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewBinding = CameraBinding.inflate(layoutInflater)
        setContentView(viewBinding.root)

        loadingScreen = findViewById(R.id.loadingScreen)
        loadingSpinner = findViewById(R.id.loadingSpinner)
        loadingText = findViewById(R.id.loadingScreenPlaceHolder)

        Glide.with(this)
            .asGif()
            .load(R.drawable.loading_spinner)
            .into(loadingSpinner)

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissions()
        }

        viewBinding.imageCaptureButton.setOnClickListener { takePhoto() }
        viewBinding.retakeButton.setOnClickListener { recreate() }
        viewBinding.usePhotoButton.setOnClickListener { usePhoto(capturedImageUri) }
        viewBinding.bottomMenu.visibility = View.GONE
        cameraExecutor = Executors.newSingleThreadExecutor()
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
                    Log.e(TAG, "Photo capture failed: ${exc.message}", exc)
                    showLoading(false)
                    showError("Capture failed")
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    currentPhotoPath?.let { path ->
                        processAndLaunchAssessment(
                            BitmapFactory.decodeFile(path),
                            Uri.fromFile(File(path)).toString()
                        )
                    }
                }
            }
        )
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

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return
        showLoading(true, "Capturing image...")

        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        val tempFile = File.createTempFile(
            "identification_check_photo_${System.currentTimeMillis()}",
            ".jpg",
            storageDir
        ).apply { deleteOnExit() }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    Log.e(TAG, "Photo capture failed: ${exc.message}", exc)
                    showLoading(false)
                    runOnUiThread {
                        Toast.makeText(baseContext, "Capture failed", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun
                        onImageSaved(output: ImageCapture.OutputFileResults){
                    val msg = "Photo capture succeeded"
                    Toast.makeText(baseContext, msg, Toast.LENGTH_SHORT).show()
                    Log.d(TAG, msg)

                    capturedImageUri = Uri.fromFile(tempFile)

                    lifecycleScope.launch {
                        viewBinding.imagePreview.setImageURI(capturedImageUri)
                        viewBinding.imagePreview.visibility = View.VISIBLE
                        viewBinding.viewFinder.visibility = View.GONE
                        viewBinding.imageCaptureButton.visibility = View.GONE
                        viewBinding.bottomMenu.visibility = View.VISIBLE
                        viewBinding.galleryButton.visibility = View.GONE
                    }
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    Log.d(TAG, "Photo capture succeeded")
                    runOnUiThread {
                        Toast.makeText(baseContext, "Photo saved", Toast.LENGTH_SHORT).show()
                    }
                    moveToNextActivity(output)
                }
            }
        )
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()
                .also {
                    it.surfaceProvider = viewBinding.viewFinder.surfaceProvider
                }

            imageCapture = ImageCapture.Builder().build()
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture)

            } catch(exc: Exception) {
                Log.e(TAG, "Use case binding failed", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun requestPermissions() {
        activityResultLauncher.launch(REQUIRED_PERMISSIONS)
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(
            baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    private fun usePhoto(imageUri: Uri) {
        val nickname = intent.getStringExtra("nickname") ?: ""
        val userId = intent.getStringExtra("userId") ?: ""
        val IotId = intent.getStringExtra("IotId")?: ""
        val type = intent.getStringExtra("type")?: ""

        val intent = Intent(this@CameraActivity, AssessPlantActivity::class.java)
        intent.putExtra("IMAGE_URI", imageUri.toString())

        intent.putExtra("nickname", nickname)
        intent.putExtra("userId", userId)
        intent.putExtra("IotId", IotId)
        intent.putExtra("type", type)

        startActivity(intent)
        finish()
    private fun moveToNextActivity(output: ImageCapture.OutputFileResults) {
        val processingType = intent.getStringExtra("cameraType") ?: ""
        val imageUri = output.savedUri?.toString() ?: ""

        showLoading(true, when(processingType) {
            "reassess" -> "Analyzing plant health..."
            else -> "Processing image..."
        })

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                when(processingType) {
                    "reassess" -> handleReassessment(imageUri)
                    else -> launchAssessmentActivity(imageUri)
                }
            } catch(e: Exception) {
                handleProcessingError(e)
            }
        }
    }

    private fun handleReassessment(imageUri: String) {
        val userId = intent.getStringExtra("userId") ?: run {
            showLoading(false)
            Toast.makeText(this, "User ID missing", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val rawPlantName = intent.getStringExtra("plantName")
        val plantName = rawPlantName ?: run {
            showLoading(false)
            Toast.makeText(this, "Plant name missing", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val ndviValue = processImage(Uri.parse(imageUri))
                val currentDate = SimpleDateFormat("dd-MM-yyyy-HH:mm", Locale.ROOT).format(Date())

                val updatePath = "users/$userId/plants/$plantName/healthIndexesWithTimestamp/$currentDate"
                Log.d("FIREBASE_UPDATE", "Updating path: $updatePath")

                val updates = hashMapOf<String, Any>(
                    "healthIndexesWithTimestamp/$currentDate" to ndviValue,
                    "latestHealthIndex" to mapOf(
                        "value" to ndviValue,
                        "timestamp" to currentDate
                    )
                )

                FirebaseDatabase.getInstance().reference
                    .child("users")
                    .child(userId)
                    .child("plants")
                    .child(plantName)
                    .updateChildren(updates)
                    .addOnCompleteListener { task ->
                        showLoading(false)
                        runOnUiThread {
                            if (task.isSuccessful) {
                                Log.d("FIREBASE_SUCCESS", "Update succeeded at: users/$userId/plants/$plantName")
                                Toast.makeText(this@CameraActivity, "Health data updated!", Toast.LENGTH_SHORT).show()
                                setResult(RESULT_OK)
                            } else {
                                Log.e("FIREBASE_ERROR", "Update failed at: users/$userId/plants/$plantName", task.exception)
                                Toast.makeText(this@CameraActivity,
                                    "Update failed: ${task.exception?.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                                setResult(RESULT_CANCELED)
                            }
                            finish()
                        }
                    }
            } catch(e: Exception) {
                handleProcessingError(e)
            }
        }
    }

    private suspend fun launchAssessmentActivity(imageUri: String) {
        withContext(Dispatchers.Main) {
            Intent(this@CameraActivity, AssessPlantActivity::class.java).apply {
                putExtra("IMAGE_URI", imageUri)
                putExtra("nickname", intent.getStringExtra("nickname"))
                putExtra("userId", intent.getStringExtra("userId"))
                putExtra("IotId", intent.getStringExtra("IotId"))
                putExtra("type", intent.getStringExtra("type"))
                startActivity(this)
            }
            showLoading(false)
            finish()
        }
    }

    private fun handleProcessingError(e: Exception) {
        Log.e(TAG, "Processing error: ${e.message}", e)
        showLoading(false)
        runOnUiThread {
            Toast.makeText(
                this@CameraActivity,
                "Error: ${e.message ?: "Unknown error"}",
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }
    }

    private fun processImage(uri: Uri): String {
        lateinit var averageVARI: String
        val bitmap = loadBitmapFromUri(contentResolver, uri)
        bitmap?.let {
            val contrastedBitmap = applyContrastStretch(it)
            val finalPixelData = extractPixelData(contrastedBitmap)
            averageVARI = calculateVARI(finalPixelData).toString()
        }
        return averageVARI
    }

    companion object {
        private const val TAG = "PlantPalCamera"
        private val REQUIRED_PERMISSIONS =
            mutableListOf (
                Manifest.permission.CAMERA
            ).apply {
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }.toTypedArray()
    }
}