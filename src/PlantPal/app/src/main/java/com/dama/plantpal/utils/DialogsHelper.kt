package com.dama.plantpal.utils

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
import com.dama.plantpal.activity.PlantFormActivity
import com.dama.plantpal.activity.PlantProfileActivity
import com.dama.plantpal.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import java.lang.ref.WeakReference

class DialogsHelper(
    private val activity: Activity,
    private val activityRef: WeakReference<out Activity>,
    private val plantRef: DatabaseReference?,
    private val database: FirebaseDatabase?,
    private val auth: FirebaseAuth?,
    private val nickname: String?
) {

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

    constructor(
        activity: Activity,
    ) : this(
        activity = activity,
        activityRef = WeakReference<Activity>(activity),
        plantRef = null,
        database = null,
        auth = null,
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
            database = database!!,
            auth = auth!!,
            nickname = nickname,
            dialogsHelper = this
        )
    }

    private fun createStyledTitle(
        text: String,
        includeTypeface: Boolean = false
    ): SpannableString {
        val darkGreen = ContextCompat.getColor(activity, R.color.darkG)
        return SpannableString(text).apply {
            setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (includeTypeface) {
                setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    private fun AlertDialog.setWhiteBackground() {
        window?.setBackgroundDrawable(ColorDrawable(ContextCompat.getColor(activity, R.color.white)))
    }

    private fun AlertDialog.configureButtons(
        positiveColor: Int = ContextCompat.getColor(activity, R.color.darkG),
        negativeColor: Int = ContextCompat.getColor(activity, R.color.red)
    ) {
        setOnShowListener {
            getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
                setTextColor(positiveColor)
                typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            }
            getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
                setTextColor(negativeColor)
                typeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            }
        }
    }

    fun showDeleteConfirmationDialog() {
        val dialog = MaterialAlertDialogBuilder(activity).apply {
            setTitle(createStyledTitle("DELETE PLANT"))
            setMessage("Are you sure you want to permanently delete this plant? IoT device attached (if any) will be considered removed.")
            setPositiveButton("DELETE") { _, _ -> operations.handlePlantDeletion() }
            setNegativeButton("CANCEL", null)
        }.create().apply {
            setWhiteBackground()
            configureButtons(
                positiveColor = ContextCompat.getColor(activity, R.color.red),
                negativeColor = ContextCompat.getColor(activity, R.color.darkG)
            )
        }
        dialog.show()
    }

    fun showImageSelectionDialog(imageEntries: List<Pair<String, String>>) {
        if (imageEntries.isEmpty()) {
            Toast.makeText(activity, "No images available", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_image_grid, null)
        val recyclerView = dialogView.findViewById<RecyclerView>(R.id.rvDialogGrid).apply {
            layoutManager = GridLayoutManager(activity, 2)
            adapter = PlantAlbumAdapter(imageEntries).apply {
                setEditMode(true)
            }

        }
        MaterialAlertDialogBuilder(activity).apply {
            setTitle(createStyledTitle("Select Profile Image"))
            setView(dialogView)
            setPositiveButton("Confirm") { _, _ ->
                (recyclerView.adapter as? PlantAlbumAdapter)?.getSelectedImage()?.let { url ->
                    operations.updateProfileImage(url)
                }
            }
            setNegativeButton("Cancel", null)
        }.create().apply {
            setWhiteBackground()
            configureButtons()
            window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }.show()
    }

    fun showReassessmentSourceDialog(
        reassessLauncher: ActivityResultLauncher<Intent>,
        galleryLauncher: ActivityResultLauncher<Intent>
    ) {
        MaterialAlertDialogBuilder(activity).apply {
            setTitle(createStyledTitle("Select Assessment Method"))
            setItems(arrayOf("Take New Photo", "Choose from Gallery")) { _, which ->
                when (which) {
                    0 -> operations.launchCameraReassessment(reassessLauncher)
                    1 -> operations.launchGalleryReassessment(galleryLauncher)
                }
            }
            setNegativeButton("Cancel", null)
        }.create().apply {
            setWhiteBackground()
        }.show()
    }

    fun showAddDeviceDialog() {
        val inputLayout = TextInputLayout(activity).apply {
            hint = "Device ID"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setHintTextColor(ColorStateList.valueOf(ContextCompat.getColor(activity, R.color.darkG)))
        }

        val inputField = TextInputEditText(activity).apply {
            setTextColor(ContextCompat.getColor(activity, R.color.darkG))
            inputType = InputType.TYPE_CLASS_NUMBER
            setPadding(32.dpToPx(), 16.dpToPx(), 32.dpToPx(), 16.dpToPx())
        }
        inputLayout.addView(inputField)

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32.dpToPx(), 16.dpToPx(), 32.dpToPx(), 16.dpToPx())
            addView(inputLayout)
        }

        MaterialAlertDialogBuilder(activity).apply {
            setTitle(createStyledTitle("CONNECT IOT DEVICE", includeTypeface = true))
            setView(container)
            setPositiveButton("ADD") { _, _ ->
                val iotId = inputField.text.toString().trim()
                if (iotId.isNotEmpty()) operations.handleDeviceConnection(iotId)
            }
            setNegativeButton("CANCEL", null)
        }.create().apply {
            setWhiteBackground()
            configureButtons()
        }.show()
    }

    fun showDeviceReassignmentDialog(
        iotId: String,
        newUserId: String,
        oldUserId: String?,
        oldNickname: String?
    ) {
        val message = SpannableString("This device is currently connected to '$oldNickname'. Do you want to move it to this plant?").apply {
            setSpan(ForegroundColorSpan(Color.DKGRAY), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        MaterialAlertDialogBuilder(activity).apply {
            setTitle(createStyledTitle("Device Already in Use"))
            setMessage(message)
            setPositiveButton("Move Device") { _, _ ->
                operations.proceedWithDeviceConnection(iotId, newUserId, oldUserId, oldNickname)
            }
            setNegativeButton("Cancel", null)
        }.create().apply {
            setWhiteBackground()
            configureButtons()
        }.show()
    }

    fun showDiseaseCheckSourceDialog(
        diseaseCheckLauncher: ActivityResultLauncher<Intent>,
        diseaseGalleryLauncher: ActivityResultLauncher<Intent>
    ) {
        MaterialAlertDialogBuilder(activity).apply {
            setTitle(createStyledTitle("Select Image Source"))
            setItems(arrayOf("Take Photo", "Choose from Gallery")) { _, which ->
                when (which) {
                    0 -> operations.launchDiseaseCamera(diseaseCheckLauncher)
                    1 -> operations.launchDiseaseGallery(diseaseGalleryLauncher)
                }
            }
            setNegativeButton("Cancel", null)
        }.create().apply {
            setWhiteBackground()
        }.show()
    }

    fun showRemoveDeviceConfirmation() {
        val message = SpannableString("Are you sure you want to remove this IoT device?").apply {
            setSpan(ForegroundColorSpan(Color.DKGRAY), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        MaterialAlertDialogBuilder(activity).apply {
            setTitle(createStyledTitle("REMOVE IOT DEVICE", includeTypeface = true))
            setMessage(message)
            setPositiveButton("REMOVE") { _, _ -> operations.removeIotDevice() }
            setNegativeButton("CANCEL", null)
        }.create().apply {
            setWhiteBackground()
            configureButtons(
                positiveColor = ContextCompat.getColor(activity, R.color.red),
                negativeColor = ContextCompat.getColor(activity, R.color.darkG)
            )
        }.show()
    }

    fun showIotConflictDialog(existingUserId: String, existingPlantName: String) {
        val message = SpannableString("This IoT ID is already used by ${existingPlantName.capitalizeEachWord()}. Move it to this plant?").apply {
            setSpan(ForegroundColorSpan(Color.DKGRAY), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        MaterialAlertDialogBuilder(activity).apply {
            setTitle(createStyledTitle("IoT ID Conflict", includeTypeface = true))
            setMessage(message)
            setPositiveButton("Move") { _, _ ->
                (activityRef.get() as? PlantFormActivity)?.apply {
                    pendingIotUpdateUserId = existingUserId
                    pendingIotUpdatePlant = existingPlantName
                    proceedWithImagePick()
                }
            }
            setNegativeButton("Cancel", null)
        }.create().apply {
            window?.setBackgroundDrawable(ColorDrawable(Color.WHITE))
            configureButtons()
        }.show()
    }

    fun showIotConflictDialog2(
        existingUserId: String,
        existingPlantName: String,
        iotId: String,
        userId: String
    ) {
        val message = SpannableString("This IoT ID is already used by ${existingPlantName.capitalizeEachWord()}. Move it to this plant?").apply {
            setSpan(ForegroundColorSpan(Color.DKGRAY), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        MaterialAlertDialogBuilder(activity).apply {
            setTitle(createStyledTitle("IoT ID Conflict", includeTypeface = true))
            setMessage(message)
            setPositiveButton("Move") { _, _ ->
                (activityRef.get() as? PlantFormActivity)?.apply {
                    pendingIotUpdateUserId = existingUserId
                    pendingIotUpdatePlant = existingPlantName
                    operations.proceedWithDeviceConnection(iotId, userId, existingUserId, existingPlantName)
                }
            }
            setNegativeButton("Cancel", null)
        }.create().apply {
            window?.setBackgroundDrawable(ColorDrawable(Color.WHITE))
            configureButtons()
        }.show()
    }

    fun showImageInstructions() {
        val darkGreen = ContextCompat.getColor(activity, R.color.darkG)
        val purple = ContextCompat.getColor(activity, R.color.purple)

        val message = SpannableString("To get the best results, make sure your whole plant is visible in the picture, and the picture is in focus and has good lighting").apply {
        setSpan(ForegroundColorSpan(darkGreen), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        setSpan(StyleSpan(Typeface.NORMAL), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        setSpan(TypefaceSpan("sans-serif-condensed"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        MaterialAlertDialogBuilder(activity).apply {
            setTitle(createStyledTitle("Instructions", includeTypeface = true))
            setMessage(message)
            setNegativeButton("Got it!") { dialog, _ ->
                dialog.dismiss()
            }
        }.create().apply {
            window?.setBackgroundDrawable(ColorDrawable(Color.WHITE))
        }.show()
    }

    private fun Int.dpToPx(): Int = (this * activity.resources.displayMetrics.density).toInt()

}