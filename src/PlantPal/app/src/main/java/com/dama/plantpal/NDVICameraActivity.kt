package com.dama.plantpal

import android.net.Uri
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File

class NDVICameraActivity : AppCompatActivity() {

    private lateinit var captureImage: ImageView
    private lateinit var processedImage: ImageView
    private lateinit var captureImageURL: Uri
    private lateinit var VARIView: TextView
    private lateinit var MPRIView: TextView
    private lateinit var TGIView: TextView
    private lateinit var GLIView: TextView

    private val cameraContract = registerForActivityResult(ActivityResultContracts.TakePicture()) {
        if (it) {
            processImage(captureImageURL)
        }
    }

    private val galleryContract = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            processImage(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ndvicamera)

        captureImageURL = createImageUri()
        captureImage = findViewById(R.id.cameraView)
        processedImage = findViewById(R.id.processedView)
        VARIView = findViewById(R.id.VARIView)
        MPRIView = findViewById(R.id.MPRIView)
        TGIView = findViewById(R.id.TGIView)
        GLIView = findViewById(R.id.GLIView)

        val buttonTakePicture = findViewById<Button>(R.id.takePicture)
        val buttonChooseFromGallery = findViewById<Button>(R.id.galleryImage)
        val backButton = findViewById<ImageView>(R.id.backButton)

//        val buttonSensors = findViewById<Button>(R.id.navigate_to_sensor_data)
//        val buttonDisease = findViewById<Button>(R.id.checkDiseases)
//        val buttonIdentification = findViewById<Button>(R.id.identifyPlant)


        buttonTakePicture.setOnClickListener {
            cameraContract.launch(captureImageURL)
        }

        buttonChooseFromGallery.setOnClickListener {
            galleryContract.launch("image/*")
        }

        backButton.setOnClickListener {
            finish()
        }
    }

    private fun createImageUri(): Uri {
        val image = File(filesDir, "camera_photos.png")
        return FileProvider.getUriForFile(this, "com.dama.plantpal.FileProvider", image)
    }

    private fun processImage(uri: Uri) {
        val bitmap = loadBitmapFromUri(contentResolver, uri)
        bitmap?.let {
            val contrastedBitmap = applyContrastStretch(it)

            captureImage.setImageBitmap(contrastedBitmap)


            val pixelData = extractPixelData(contrastedBitmap)
            val finalBitmap = applyVARIThresholding(contrastedBitmap, pixelData)



            processedImage.setImageBitmap(finalBitmap)

            val finalPixelData = extractPixelData(finalBitmap)
            val averageVARI = calculateVARI(finalPixelData)
            val averageMPRI = calculateMPRI(finalPixelData)
            val averageGLI = calculateGLI(finalPixelData)
            val averageTGI = calculateTGI(finalPixelData)

            VARIView.text = String.format("Final VARI: %.2f", averageVARI)
            MPRIView.text = String.format("Final MPRI: %.2f", averageMPRI)
            GLIView.text = String.format("Final GLI: %.2f", averageGLI)
            TGIView.text = String.format("Final TGI: %.2f", averageTGI)
        }
    }
    //moved all other util functions to ImageProcessingUtils.kt, since they are being reused in AssessPlantActivity.kt
}

