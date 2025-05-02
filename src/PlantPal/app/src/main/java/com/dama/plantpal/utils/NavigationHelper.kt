package com.dama.plantpal.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import com.dama.plantpal.activity.PlantProfileActivity

object NavigationHelper {

    fun navigateToPlantProfile(
        activity: Activity,
        plantName: String
    ) {
        Intent(activity, PlantProfileActivity::class.java).apply {
            putExtra("PLANT_NAME", plantName)
            activity.startActivity(this)
        }
        activity.finish()
    }

    fun handleFailure(context: Context, exception: Exception?) {
        Log.e("NavigationHelper", "Navigation failed", exception)
        Toast.makeText(
            context,
            "Failed to save plant: ${exception?.message}",
            Toast.LENGTH_SHORT
        ).show()
    }

}