package com.dama.plantpal

import android.os.Bundle
import android.util.Log
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*

class DisplaySensorDataActivity : AppCompatActivity() {
    private lateinit var firebaseDatabase: FirebaseDatabase
    private lateinit var sensorRef: DatabaseReference
    private lateinit var retrieveTV: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_display_sensor_data)

        firebaseDatabase = FirebaseDatabase.getInstance()
        sensorRef = firebaseDatabase.getReference("Sensors")
        retrieveTV = findViewById(R.id.idTVRetrieveData)

        //for anisa :>> proof of work
        logEntireRefData()
    }

    private fun logEntireRefData() {
        sensorRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val data = snapshot.value
                retrieveTV.text = "Full Data: $data"
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e("FirebaseError", "Error fetching data: ${error.message}")
                Toast.makeText(
                    this@DisplaySensorDataActivity,
                    "Failed to do read data: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }
}
