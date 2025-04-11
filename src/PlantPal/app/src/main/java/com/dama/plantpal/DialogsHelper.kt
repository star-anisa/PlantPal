package com.dama.plantpal

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import java.lang.ref.WeakReference

class DialogsHelper constructor(
    private val activity: Activity,
    private val activityRef: WeakReference<out Activity>,
    private val plantRef: DatabaseReference?,
    private val database: FirebaseDatabase,
    private val auth: FirebaseAuth,
    private val nickname: String?
) {
    constructor(
        activity: PlantProfileActivity,
        plantRef: DatabaseReference,
        database: FirebaseDatabase,
        auth: FirebaseAuth,
        nickname: String
    ) : this(
        activity = activity,
        activityRef = WeakReference<Activity>(activity),
        plantRef = plantRef,
        database = database,
        auth = auth,
        nickname = nickname
    )

    constructor(
        activity: PlantFormActivity,
        database: FirebaseDatabase,
        auth: FirebaseAuth
    ) : this(
        activity = activity,
        activityRef = WeakReference<Activity>(activity),
        plantRef = null,
        database = database,
        auth = auth,
        nickname = null
    )

    private val operations: DialogOperations by lazy {
        require(activity is PlantProfileActivity) { "Operations can only be initialized for PlantProfileActivity" }
        requireNotNull(plantRef) { "plantRef must not be null for operations" }
        requireNotNull(nickname) { "nickname must not be null for operations" }

        DialogOperations(
            activity = activity,
            activityRef = WeakReference(activity),
            plantRef = plantRef,
            database = database,
            auth = auth,
            nickname = nickname,
            dialogsHelper = this
        )
    }


    fun showDeleteConfirmationDialog() {
        val darkGreen = ContextCompat.getColor(activity, R.color.darkG)
        val whiteColor = ContextCompat.getColor(activity, R.color.white)
        val redColor = ContextCompat.getColor(activity, R.color.red)

        val title = SpannableString("DELETE PLANT").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        MaterialAlertDialogBuilder(activity)
            .setTitle(title)
            .setMessage("Are you sure you want to permanently delete this plant? Iot device attached will be considered removed.")
            .setPositiveButton("DELETE") { _, _ ->
               operations.handlePlantDeletion()
            }
            .setNegativeButton("CANCEL", null)
            .create()
            .apply {
                window?.setBackgroundDrawable(ColorDrawable(whiteColor))
                show()
                getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(redColor)
                getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(darkGreen)
            }
    }

    fun showImageSelectionDialog(imageUrls: List<String>) {
        if (imageUrls.isEmpty()) {
            Toast.makeText(activity, "No images available in the PlantPal album", Toast.LENGTH_SHORT).show()
            return
        }

        val darkGreen = ContextCompat.getColor(activity, R.color.darkG)
        val whiteColor = ContextCompat.getColor(activity, R.color.white)
        val redColor = ContextCompat.getColor(activity, R.color.red)

        val dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_image_grid, null)
        val recyclerView = dialogView.findViewById<RecyclerView>(R.id.rvDialogGrid).apply {
            layoutManager = GridLayoutManager(activity, 3)
            adapter = AlbumAdapter(activity,imageUrls)
        }

        val title = SpannableString("Select Profile Image").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(title)
            .setView(dialogView)
            .setPositiveButton("Confirm") { _, _ ->
                (recyclerView.adapter as? AlbumAdapter)?.getSelectedImage()?.let { url ->
                    operations.updateProfileImage(url)
                }
            }
            .setNegativeButton("Cancel", null)
            .create()

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(whiteColor))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
            setTextColor(darkGreen)
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        }

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
            setTextColor(redColor)
            typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        }
    }

    fun showReassessmentSourceDialog(
        reassessLauncher: ActivityResultLauncher<Intent>,
        galleryLauncher: ActivityResultLauncher<Intent>
    ) {
        val darkGreen = ContextCompat.getColor(activity, R.color.darkG)
        val whiteColor = ContextCompat.getColor(activity, R.color.white)

        val title = SpannableString("Select Assessment Method").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(title)
            .setItems(arrayOf("Take New Photo", "Choose from Gallery")) { _, which ->
                when (which) {
                    0 -> operations.launchCameraReassessment(reassessLauncher)
                    1 -> operations.launchGalleryReassessment(galleryLauncher)
                }
            }
            .setNegativeButton("Cancel", null)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(whiteColor))
        dialog.show()
    }

    fun showAddDeviceDialog() {
        val darkGreen = ContextCompat.getColor(activity, R.color.darkG)
        val redColor = ContextCompat.getColor(activity, R.color.red)
        val whiteColor = ContextCompat.getColor(activity, R.color.white)

        val inputLayout = com.google.android.material.textfield.TextInputLayout(activity).apply {
            hint = "Device ID"
            boxBackgroundMode = com.google.android.material.textfield.TextInputLayout.BOX_BACKGROUND_OUTLINE
            setHintTextColor(ColorStateList.valueOf(darkGreen))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val inputField = com.google.android.material.textfield.TextInputEditText(activity).apply {
            setTextColor(darkGreen)
            typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            inputType = InputType.TYPE_CLASS_NUMBER
            setPadding(32.dpToPx(), 16.dpToPx(), 32.dpToPx(), 16.dpToPx())
        }

        inputLayout.addView(inputField)

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32.dpToPx(), 16.dpToPx(), 32.dpToPx(), 16.dpToPx())
            addView(inputLayout)
        }

        val title = SpannableString("CONNECT IOT DEVICE").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(title)
            .setView(container)
            .setPositiveButton("ADD") { dialogInterface, _ ->
                val iotId = inputField.text.toString().trim()
                if (iotId.isNotEmpty()) {
                    operations.handleDeviceConnection(iotId)
                }
                dialogInterface.dismiss()
            }
            .setNegativeButton("CANCEL", null)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(whiteColor))
        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
            setTextColor(darkGreen)
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        }
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
            setTextColor(redColor)
            typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        }
    }

    fun showDeviceReassignmentDialog(
        iotId: String,
        newUserId: String,
        oldUserId: String?,
        oldnickname: String?
    ) {
        val darkGreen = ContextCompat.getColor(activity, R.color.darkG)
        val whiteColor = ContextCompat.getColor(activity, R.color.white)
        val redColor = ContextCompat.getColor(activity, R.color.red)

        val title = SpannableString("Device Already in Use").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val message = SpannableString("This device is currently connected to '$oldnickname'. " +
                "Do you want to move it to this plant?").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Move Device") { _, _ ->
                operations.proceedWithDeviceConnection(iotId, newUserId, oldUserId, oldnickname)
            }
            .setNegativeButton("Cancel", null)
            .create()
            .apply {
                window?.setBackgroundDrawable(ColorDrawable(whiteColor))
                show()

                getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(darkGreen)
                getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(redColor)
            }
    }

    fun showDiseaseCheckSourceDialog(
        diseaseCheckLauncher: ActivityResultLauncher<Intent>,
        diseaseGalleryLauncher: ActivityResultLauncher<Intent>
    ) {
        val darkGreen = ContextCompat.getColor(activity, R.color.darkG)
        val whiteColor = ContextCompat.getColor(activity, R.color.white)

        val title = SpannableString("Select Image Source").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        MaterialAlertDialogBuilder(activity)
            .setTitle(title)
            .setItems(arrayOf("Take Photo", "Choose from Gallery")) { _, which ->
                when (which) {
                    0 -> operations.launchDiseaseCamera(diseaseCheckLauncher)
                    1 -> operations.launchDiseaseGallery(diseaseGalleryLauncher)
                }
            }
            .setNegativeButton("Cancel", null)
            .create()
            .apply {
                window?.setBackgroundDrawable(ColorDrawable(whiteColor))
                show()
            }
    }


    fun showRemoveDeviceConfirmation() {

        val darkGreen = ContextCompat.getColor(activity, R.color.darkG)
        val redColor = ContextCompat.getColor(activity, R.color.red)
        val whiteColor = ContextCompat.getColor(activity, R.color.white)

        val title = SpannableString("REMOVE IOT DEVICE").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val message = SpannableString("Are you sure you want to remove this IoT device?").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("REMOVE") { _, _ -> operations.removeIotDevice() }
            .setNegativeButton("CANCEL", null)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(whiteColor))

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
            setTextColor(redColor)
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        }

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
            setTextColor(darkGreen)
            typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        }
    }

    fun showIotConflictDialog(existingUserId: String, existingPlantName: String) {
        val darkGreen = ContextCompat.getColor(activity, R.color.darkG)
        val redColor = ContextCompat.getColor(activity, R.color.red)

        val title = SpannableString("IoT ID Conflict").apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val message = SpannableString("This IoT ID is already used by ${existingPlantName.capitalizeEachWord()}. Move it to this plant?").apply {
            setSpan(ForegroundColorSpan(Color.DKGRAY), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        MaterialAlertDialogBuilder(activity)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Move") { _, _ ->
                (activityRef.get() as? PlantFormActivity)?.apply {
                    pendingIotUpdateUserId = existingUserId
                    pendingIotUpdatePlant = existingPlantName
                    proceedWithImagePick()
                }
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .create().apply {
                window?.setBackgroundDrawable(ColorDrawable(Color.WHITE))
                show()
                getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(darkGreen)
                getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(redColor)
            }
    }

    private fun Int.dpToPx(): Int = (this * activity.resources.displayMetrics.density).toInt()

}