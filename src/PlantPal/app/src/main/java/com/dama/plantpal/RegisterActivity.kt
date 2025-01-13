package com.dama.plantpal

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth

class RegisterActivity : AppCompatActivity() {

    lateinit var auth: FirebaseAuth
    var toastMessage = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()

        findViewById<Button>(R.id.buttonRegister).setOnClickListener {
            performRegistration()
        }
        findViewById<TextView>(R.id.oldUser).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    fun performRegistration() {
        val email = findViewById<EditText>(R.id.editEmail).text.toString().trim()
        val password = findViewById<EditText>(R.id.editTextPassword).text.toString().trim()
        val passwordConfirm = findViewById<EditText>(R.id.editTextPassword2).text.toString().trim()

        if (email.isEmpty() || password.isEmpty() || passwordConfirm.isEmpty()) {
            toastMessage = "Please fill in all fields"
            Toast.makeText(this, toastMessage, Toast.LENGTH_SHORT).show()

        }

        if (password != passwordConfirm) {
            toastMessage = "Passwords do not match. Please try again."
            Toast.makeText(this, toastMessage, Toast.LENGTH_LONG).show()
        }

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    toastMessage = "Registration successful!"
                    Toast.makeText(this, toastMessage, Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                } else {
                    val errorMessage = task.exception?.message ?: "Unknown error occurred"
                    toastMessage = "Registration failed: $errorMessage"
                    Toast.makeText(this, toastMessage, Toast.LENGTH_SHORT).show()
                }
            }

    }
}

