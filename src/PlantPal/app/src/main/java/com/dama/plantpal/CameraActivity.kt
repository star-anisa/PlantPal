package com.dama.plantpal

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import android.util.Log
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.dama.plantpal.databinding.CameraBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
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
    private var currentPhotoPath: String? = null

    private val activityResultLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        )
        { permissions ->
            var permissionGranted = true
            permissions.entries.forEach {
                if (it.key in REQUIRED_PERMISSIONS && !it.value)
                    permissionGranted = false
            }
            if (!permissionGranted) {
                showToast(
                    this,
                    "Permission request denied")
            } else {
                startCamera()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewBinding = CameraBinding.inflate(layoutInflater)
        setContentView(viewBinding.root)
        setupCameraOrGalleryFlow()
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
        cameraExecutor = Executors.newSingleThreadExecutor()
        processGalleryImage()
    }

    private fun handleCameraFlow() {
        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissions()
        }

        showImageInstructions()

        viewBinding.imageCaptureButton.setOnClickListener { takePhoto() }
        cameraExecutor = Executors.newSingleThreadExecutor()
    }

    private fun showImageInstructions() {
        val darkGreen = ContextCompat.getColor(this, R.color.darkG)
        val purple = ContextCompat.getColor(this, R.color.purple)

        val title = SpannableString("Instructions").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.NORMAL), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val message = SpannableString("To get the best results, make sure your whole plant is visible in the picture, and the picture is in focus and has good lighting").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.NORMAL), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("Got it!") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(ContextCompat.getColor(this, R.color.white)))

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.let { button ->
            button.setTextColor(purple)
            button.typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        }
    }

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return

        val photoFile = createImageFile().also { file ->
            currentPhotoPath = file.absolutePath
        }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    showError("Capture failed")
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    currentPhotoPath?.let { path ->
                        val imageUri = Uri.fromFile(File(path))
                        processAndLaunchAssessment(imageUri)
                    }
                }
            }
        )
    }

    private fun processGalleryImage() {
        intent.getStringExtra("galleryImageUri")?.let { uriString ->
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val uri = Uri.parse(uriString)

                    try {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (e: SecurityException) {
                        val tempFile = createImageFile()
                        contentResolver.openInputStream(uri)?.use { input ->
                            tempFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        currentPhotoPath = tempFile.absolutePath
                    }

                    val finalUri = currentPhotoPath?.let { Uri.fromFile(File(it)) } ?: uri

                    val bitmap = loadBitmapFromUri(contentResolver, finalUri)
                    bitmap?.let {
                        withContext(Dispatchers.Main) {
                            viewBinding.imagePreview.setImageBitmap(bitmap)
                            viewBinding.imagePreview.visibility = View.VISIBLE

                            processAndLaunchAssessment(finalUri)
                        }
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

    private fun processAndLaunchAssessment(imageUri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                when (intent.getStringExtra("assessmentType")) {
                    "disease" -> {
                        withContext(Dispatchers.Main) {
                            launchDiseaseAssessment(imageUri.toString())
                        }
                    }

                    else -> {

                        withContext(Dispatchers.Main) {
                                launchAssessmentActivity(imageUri.toString())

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
            putExtra("nickname", intent.getStringExtra("nickname"))
            val userId = intent.getStringExtra("userId") ?: ""
            putExtra("userId", userId)
            startActivity(this)
        }
        finish()
    }

    private fun launchAssessmentActivity(imageUri: String) {
        Intent(this, AssessPlantActivity::class.java).apply {
            putExtra("pendingIotUserId", intent.getStringExtra("pendingIotUserId"))
            putExtra("pendingIotPlant", intent.getStringExtra("pendingIotPlant"))
            putExtra("IMAGE_URI", imageUri)
            putExtra("nickname", intent.getStringExtra("nickname"))
//            putExtra("plantName", intent.getStringExtra("plantName"))
            putExtra("userId", intent.getStringExtra("userId"))
            putExtra("IotId", intent.getStringExtra("IotId"))
            putExtra("type", intent.getStringExtra("type"))
            putExtra("assessmentType", intent.getStringExtra("assessmentType"))
            startActivity(this)
        }
        finish()
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun showError(message: String) {
        runOnUiThread {
            showToast(this, message)
            finish()
        }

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
                    this, cameraSelector, preview, imageCapture
                )

            } catch (exc: Exception) {
                Log.e(TAG, "Use case binding failed", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun requestPermissions() {
        activityResultLauncher.launch(REQUIRED_PERMISSIONS)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::cameraExecutor.isInitialized) {
            cameraExecutor.shutdown()
        }
    }

    private fun handleProcessingError(e: Exception) {
        Log.e(TAG, "Processing error: ${e.message}", e)
        runOnUiThread {
            showToast(
                this@CameraActivity,
                "Error: ${e.message ?: "Unknown error"}")
            finish()
        }
    }

    companion object {
        private const val TAG = "PlantPalCamera"
        private val REQUIRED_PERMISSIONS =
            mutableListOf(
                Manifest.permission.CAMERA
            ).apply {
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }.toTypedArray()
    }
}