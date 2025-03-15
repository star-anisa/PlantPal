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
import java.io.File

class CameraActivity : AppCompatActivity() {
    private lateinit var viewBinding: CameraBinding
    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var capturedImageUri: Uri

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