package com.dama.plantpal

import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast

object NavigationHelper {

    fun navigateToPlantProfile(
        context: Context,
        plantName: String,
        flags: Int = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
    ) {
        Intent(context, PlantProfileActivity::class.java).apply {
            this.flags = flags
            putExtra("PLANT_NAME", plantName)
            context.startActivity(this)
        }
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