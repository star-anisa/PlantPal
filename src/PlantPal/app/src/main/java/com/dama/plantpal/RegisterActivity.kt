package com.dama.plantpal

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase // Import Firebase Database

class RegisterActivity : AppCompatActivity() {

    lateinit var auth: FirebaseAuth
    private val database = FirebaseDatabase.getInstance().reference // Database reference
    var toastMessage = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()

        findViewById<TextView>(R.id.registerButton).setOnClickListener {
            performRegistration()
        }
        findViewById<TextView>(R.id.oldUser).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun performRegistration() {
        val username = findViewById<EditText>(R.id.editUsername).text.toString().trim()
        val email = findViewById<EditText>(R.id.editEmail).text.toString().trim()
        val password = findViewById<EditText>(R.id.editTextPassword).text.toString().trim()
        val passwordConfirm = findViewById<EditText>(R.id.editTextPassword2).text.toString().trim()

        if (username.isEmpty() || email.isEmpty() || password.isEmpty() || passwordConfirm.isEmpty()) {
            toastMessage = "Please fill in all fields"
            Toast.makeText(this, toastMessage, Toast.LENGTH_SHORT).show()
            return
        }

        if (password != passwordConfirm) {
            toastMessage = "Passwords do not match. Please try again."
            Toast.makeText(this, toastMessage, Toast.LENGTH_LONG).show()
            return
        }

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    val uid = user?.uid

                    if (uid != null) {
                        val userMap = mapOf(
                            "username" to username,
                        )
                        database.child("users").child(uid).setValue(userMap)
                            .addOnCompleteListener { dbTask ->
                                if (dbTask.isSuccessful) {
                                    toastMessage = "Registration successful!"
                                    Toast.makeText(this, toastMessage, Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this, LoginActivity::class.java))
                                    finish()
                                } else {
                                    val error = dbTask.exception?.message ?: "Database error"
                                    Toast.makeText(this, "Error: $error", Toast.LENGTH_SHORT).show()
                                }
                            }
                    }
                } else {
                    val errorMessage = task.exception?.message ?: "Unknown error occurred"
                    toastMessage = "Registration failed: $errorMessage"
                    Toast.makeText(this, toastMessage, Toast.LENGTH_SHORT).show()
                }
            }
    }
}

