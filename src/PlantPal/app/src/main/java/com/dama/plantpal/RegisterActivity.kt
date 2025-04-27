package com.dama.plantpal

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private val database = FirebaseDatabase.getInstance().reference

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

        when {
            username.isEmpty() || email.isEmpty() || password.isEmpty() || passwordConfirm.isEmpty() -> {
                showToast(this, "Please fill in all fields")
                return
            }
            password != passwordConfirm -> {
                showToast(this,"Passwords do not match. Please try again.")
                return
            }
            else -> {
                auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this) { registrationTask ->
                        if (registrationTask.isSuccessful) {
                            val user = auth.currentUser
                            user?.let {
                                it.sendEmailVerification()
                                    .addOnCompleteListener { verificationTask ->
                                        if (verificationTask.isSuccessful) {
                                            saveUserToDatabase(it.uid, username)
                                        } else {
                                            showToast(this, "Failed to send verification email: ${verificationTask.exception?.message}")
                                        }
                                    }
                            }
                        } else {
                            showToast(this, "Registration failed: ${registrationTask.exception?.message}")
                        }
                    }
            }
        }
    }

    private fun saveUserToDatabase(uid: String, username: String) {
        val userMap = mapOf("username" to username)
        database.child("users").child(uid).setValue(userMap)
            .addOnCompleteListener { dbTask ->
                if (dbTask.isSuccessful) {
                    showToast(this, "Verification email sent. Please check your inbox.")
                    auth.signOut()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                } else {
                    showToast(this, "Failed to save user data: ${dbTask.exception?.message}")
                }
            }
    }

}