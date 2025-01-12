package com.dama.plantpal

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*

class DisplaySensorDataActivity : AppCompatActivity() {
    private lateinit var firebaseDatabase: FirebaseDatabase
    private lateinit var databaseReference: DatabaseReference
    private lateinit var sensorRef: DatabaseReference
    private lateinit var retrieveTV: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_display_sensor_data)
        firebaseDatabase = FirebaseDatabase.getInstance()
        databaseReference = firebaseDatabase.getReference()
        sensorRef = databaseReference.child("Sensors")
        retrieveTV = findViewById(R.id.idTVRetrieveData)
        getData()
    }

    private fun getData() {
        databaseReference.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                sensorRef.child("temperatureData")
                val value = snapshot.getValue(String::class.java)
                retrieveTV.text = value ?: "No data available"
            }

            override fun onCancelled(error: DatabaseError) {
                // Handle errors
                Toast.makeText(this@DisplaySensorDataActivity, "Failed to get data: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
