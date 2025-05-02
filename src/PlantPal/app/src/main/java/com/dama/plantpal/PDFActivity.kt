package com.dama.plantpal

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class PDFActivity : AppCompatActivity() {
    private var pdfRenderer: PdfRenderer? = null
    private lateinit var pdfFile: File

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pdfactivity)

        pdfFile = copyPdfFromAssetsToInternalStorage()
        val container = findViewById<LinearLayout>(R.id.pdfPagesContainer)

        try {
            val parcelFileDescriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            pdfRenderer = PdfRenderer(parcelFileDescriptor)
            renderAllPages(container)
        } catch (e: IOException) {
            e.printStackTrace()
            showToast(this, "Failed to open PDF")
        }
    }

    private fun renderAllPages(container: LinearLayout) {
        val displayMetrics = resources.displayMetrics
        val screenWidth = displayMetrics.widthPixels

        pdfRenderer?.let { renderer ->
            for (i in 0 until renderer.pageCount) {
                val page = renderer.openPage(i)
                val bitmap = Bitmap.createBitmap(
                    screenWidth,
                    (screenWidth * page.height / page.width).toInt(),
                    Bitmap.Config.ARGB_8888
                )

                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()

                val imageView = ImageView(this).apply {
                    setImageBitmap(bitmap)
                    adjustViewBounds = true
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(0, 0, 0, 16.dpToPx())
                    }
                }

                container.addView(imageView)
            }
        }
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    private fun copyPdfFromAssetsToInternalStorage(): File {
        val assetManager = assets
        val inputStream = assetManager.open("user_manual.pdf")

        val file = File(filesDir, "user_manual.pdf")
        val outputStream = FileOutputStream(file)

        inputStream.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }

        return file
    }

}