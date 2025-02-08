package com.dama.plantpal

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        findViewById<TextView>(R.id.loginButton).setOnClickListener {
            performLogin()
        }
        findViewById<TextView>(R.id.newUser).setOnClickListener {
            startActivity(Intent(this, HomePageActivity::class.java))
            finish()
        }
    }

    private fun performLogin() {
        val email = findViewById<EditText>(R.id.editEmail).text.toString().trim()
        val password = findViewById<EditText>(R.id.editTextPassword).text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill in all the fields", Toast.LENGTH_SHORT).show()
            return
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null) {
                        Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this, NDVICameraActivity::class.java)
                        startActivity(intent)
//                        finish() // commenting out this function call makes it so that you are not logged out when you exit the app, would it be better to remove this?
                    } else {
                        Toast.makeText(this, "Please ensure you have made an account", Toast.LENGTH_LONG).show()
                    }
                } else {
                    val errorMessage = task.exception?.message ?: "Unknown error occurred"
                    Log.w("Login", "signInWithEmail:failure", task.exception)
                    Toast.makeText(this, "Login failed: $errorMessage", Toast.LENGTH_SHORT).show()
                }
            }
    }
}
