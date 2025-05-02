package com.dama.plantpal.utils

import android.app.Activity
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import com.bumptech.glide.Glide
import com.dama.plantpal.R
import java.io.File
import java.io.FileOutputStream

class LoadingHelper(private val activity: Activity) {
    private var loadingScreen: View? = null
    private var loadingText: TextView? = null
    private var loadingSpinner: ImageView? = null


    fun init(loadingViewId: Int, loadingSpinnerId: Int, textViewId: Int) {
        loadingScreen = activity.findViewById(loadingViewId)
        loadingSpinner = activity.findViewById(loadingSpinnerId)
        loadingText = activity.findViewById(textViewId)
        loadingSpinner?.let { spinner ->
            Glide.with(activity)
                .asGif()
                .load(R.drawable.loading_spinner)
                .into(spinner)
        }
    }

    fun showLoading(message: String) {
        activity.runOnUiThread {
            loadingScreen?.visibility = View.VISIBLE
            loadingText?.text = message
        }
    }

    fun hideLoading() {
        activity.runOnUiThread {
            loadingScreen?.visibility = View.GONE
        }
    }

    fun cleanup() {
        loadingScreen = null
        loadingText = null
    }
}