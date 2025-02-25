package com.dama.plantpal

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import android.app.Activity
import android.net.Uri
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class PlantFormActivity : AppCompatActivity() {
    private lateinit var database: DatabaseReference
    private lateinit var auth: FirebaseAuth
    private lateinit var plantIdResultLauncher: ActivityResultLauncher<Intent>


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plant_form)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance().reference

        val IotRadioGroup = findViewById<RadioGroup>(R.id.radioGroup2)
        val IotIdInput = findViewById<EditText>(R.id.editIotId)
        val nicknameInput = findViewById<EditText>(R.id.editNickname)
        val indoorRadio = findViewById<RadioButton>(R.id.radio_indoor)
        val outdoorRadio = findViewById<RadioButton>(R.id.radio_outdoor)
        val assessPlantButton = findViewById<Button>(R.id.buttonAssessPlant)
        val registerButton = findViewById<TextView>(R.id.registerButton)
        val backButton = findViewById<ImageView>(R.id.backButton)


        IotRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.radio_yes -> {
                    IotIdInput.visibility = View.VISIBLE
                    IotIdInput.text?.clear()
                }

                R.id.radio_no -> {
                    IotIdInput.visibility = View.GONE
                    IotIdInput.text?.clear()
                }
            }
        }

        backButton.setOnClickListener {
//            startActivity(Intent(this, HomePageActivity::class.java)) // removed this so that when it finishes it will go to the last activity in the back stack and not start a new homepage activity
            finish()
        }

        assessPlantButton.setOnClickListener {
            val intent = Intent(this, AssessPlantActivity::class.java)
            plantIdResultLauncher.launch(intent)
        }

        plantIdResultLauncher =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val data = result.data?.getStringExtra("Plant_Identity_Info")
                    val data2 = result.data?.getStringExtra("Plant_Sensor_Info")
                    val data3 = result.data?.getStringExtra("NDVI_Data")
                    val data4 = result.data?.getStringExtra("Selected_Image_Uri")
//                    val data5 = result.data?.getStringExtra("Selected_Image_Base64")

                    Log.d("Plant_Identity_Info", data.toString())
                    Log.d("Plant_Sensor_Info", data2.toString())
                    Log.d("NDVI_Data", data3.toString())
                    Log.d("Selected_Image_Uri", data4.toString())
//                    Log.d("Selected_Image_Base64", data5.toString())

                }
            }

        registerButton.setOnClickListener {
            val nickname = nicknameInput.text.toString().trim()
            val isIndoor = when {
                indoorRadio.isChecked -> "Indoor"
                outdoorRadio.isChecked -> "Outdoor"
                else -> ""
            }
            val IotChecked = IotRadioGroup.checkedRadioButtonId
            val IotId =
                if (IotChecked == R.id.radio_yes) IotIdInput.text.toString().trim() else "None"

            if (nickname.isEmpty()) {
                Toast.makeText(this, "Please enter a nickname", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (isIndoor.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please select if the plant is indoor or outdoor",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            if (IotChecked == -1) {
                Toast.makeText(
                    this,
                    "Please select if an IoT device is connected",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            if (IotChecked == R.id.radio_yes && IotId.isEmpty()) {
                Toast.makeText(this, "Please enter an IoT device ID", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }


            val userId = auth.currentUser?.uid
            if (userId != null) {
                val plantsRef = database.child("users").child(userId).child("plants")
                plantsRef.child(nickname)
                    .addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            if (snapshot.exists()) {
                                Toast.makeText(
                                    this@PlantFormActivity,
                                    "Plant with this nickname already exists",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
//                            val plantDetails = intent.getStringExtra("plantIdentificationResults")
//                            Log.d("Plant ID results", plantDetails.toString())

//                            val plantDetailsIntent = Intent(this@PlantFormActivity, AssessPlantActivity::class.java)
//                            startActivity(intent)
//                            Log.d("Plant ID results", plantDetailsIntent.toString())


                                val plantData = mapOf(
                                    "favorite" to "no",
                                    "IotId" to IotId,
                                    "type" to isIndoor,
                                    "image" to "image"
                                )
                                plantsRef.child(nickname).setValue(plantData)
                                    .addOnSuccessListener {
                                        Toast.makeText(
                                            this@PlantFormActivity,
                                            "Plant added successfully!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    .addOnFailureListener {
                                        Toast.makeText(
                                            this@PlantFormActivity,
                                            "Failed to add plant",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            }
                        }

                        override fun onCancelled(error: DatabaseError) {
                            Toast.makeText(
                                this@PlantFormActivity,
                                "Database error: ${error.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    })
            } else {
                Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
