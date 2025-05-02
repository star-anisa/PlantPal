package com.dama.plantpal.utils

import com.google.firebase.auth.FirebaseAuth

import android.app.Activity
import android.content.Intent
import android.util.Log
import android.widget.ImageView
import androidx.activity.result.ActivityResultLauncher
import com.bumptech.glide.Glide
import com.dama.plantpal.activity.CameraActivity
import com.dama.plantpal.activity.HomePageActivity
import com.dama.plantpal.activity.PlantProfileActivity
import com.dama.plantpal.R
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.lang.ref.WeakReference

class DialogOperations(
    private val activity: Activity,
    private val activityRef: WeakReference<PlantProfileActivity>,
    private val plantRef: DatabaseReference,
    private val database: FirebaseDatabase,
    private val auth: FirebaseAuth,
    private val nickname: String,
    private val dialogsHelper: DialogsHelper
) {
    private val latestPlantImage: ImageView by lazy { (activity as Activity).findViewById(R.id.latestPlantImage) }

    fun handlePlantDeletion() {

        plantRef.child("IotId").get().addOnSuccessListener { snapshot ->
            val iotId = snapshot.getValue(String::class.java) ?: "None"

            if (iotId != "None") {
                val sensorUpdates = hashMapOf<String, Any>(
                    "Sensors/$iotId/connectedUser" to "None",
                    "Sensors/$iotId/connectedPlant" to "None"
                )
                database.reference.updateChildren(sensorUpdates)
            }

            plantRef.removeValue().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    showToast(activity, "Plant deleted")
                    activity.startActivity(Intent(activity, HomePageActivity::class.java))
                    activity.finish()
                } else {
                    showToast(activity, "Deletion failed")
                }
            }
        }
    }

    fun launchCameraReassessment(reassessLauncher: ActivityResultLauncher<Intent>) {
        val intent = Intent(activity, CameraActivity::class.java).apply {
            putExtra("assessmentType", "reassess")
            putExtra("nickname", nickname)
            putExtra("userId", auth.currentUser?.uid)
        }
        reassessLauncher.launch(intent)
    }

    fun launchGalleryReassessment(galleryLauncher: ActivityResultLauncher<Intent>) {
        val galleryIntent = Intent(Intent.ACTION_PICK).apply {
            type = "image/*"
        }
        galleryLauncher.launch(galleryIntent)
    }

    fun launchDiseaseCamera(diseaseCheckLauncher: ActivityResultLauncher<Intent>) {
        val intent = Intent(activity, CameraActivity::class.java).apply {
            putExtra("assessmentType", "disease")
            putExtra("nickname", nickname)
            putExtra("userId", auth.currentUser?.uid)
        }
        diseaseCheckLauncher.launch(intent)
    }

    fun launchDiseaseGallery(diseaseGalleryLauncher: ActivityResultLauncher<Intent>) {
        val galleryIntent = Intent(Intent.ACTION_PICK).apply {
            type = "image/*"
        }
        diseaseGalleryLauncher.launch(galleryIntent)
    }


    fun updateProfileImage(imageUrl: String) {
        val userId = auth.currentUser?.uid ?: return
        database.reference.child("users").child(userId).child("plants").child(nickname)
            .child("image").setValue(imageUrl)
            .addOnSuccessListener {
                Glide.with(activity)
                    .load(imageUrl)
                    .into(latestPlantImage)
                showToast(activity, "Profile image updated")
            }
            .addOnFailureListener {
                showToast(activity, "Failed to update image")
            }
    }

    fun handleDeviceConnection(iotId: String) {
        val userId = auth.currentUser?.uid ?: return

        database.reference.child("users").addListenerForSingleValueEvent(object : ValueEventListener {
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
                    dialogsHelper.showDeviceReassignmentDialog(iotId, userId, existingUserId, existingPlantName)
                } else {

                    proceedWithDeviceConnection(iotId, userId, existingUserId, existingPlantName)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                showToast(activity, "Database error: ${error.message}")
            }
        })
    }

    fun proceedWithDeviceConnection(
        iotId: String,
        newUserId: String,
        oldUserId: String?,
        oldnickname: String?
    ) {
        val updates = hashMapOf<String, Any>()

        Log.d("operations call", oldUserId + oldnickname)
        if (oldUserId != null && oldnickname != null) {
            updates["users/$oldUserId/plants/$oldnickname/IotId"] = "None"
        }

        updates["users/$newUserId/plants/$nickname/IotId"] = iotId
        updates["Sensors/$iotId/connectedUser"] = newUserId
        updates["Sensors/$iotId/connectedPlant"] = nickname

        database.reference.updateChildren(updates).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                activityRef.get()?.loadPlantData()
                showToast(
                    activity,
                    "Device connected successfully")
            } else {
                showToast(
                    activity,
                    "Connection failed: ${task.exception?.message}")
            }
        }
    }

    fun removeIotDevice() {
        plantRef.child("IotId").get().addOnSuccessListener { snapshot ->
            val currentIotId = snapshot.getValue(String::class.java) ?: "None"

            if (currentIotId != "None") {
                val updates = hashMapOf<String, Any>(
                    "users/${auth.uid}/plants/$nickname/IotId" to "None",
                    "Sensors/$currentIotId/connectedUser" to "None",
                    "Sensors/$currentIotId/connectedPlant" to "None"
                )

                database.reference.updateChildren(updates).addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        showToast(activity, "Device removed")
                        activityRef.get()?.loadPlantData()
                    } else {
                        showToast(activity, "Failed to update sensor")
                    }
                }
            }
        }
    }
}