package com.dama.plantpal.activity

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.dama.plantpal.BuildConfig
import com.dama.plantpal.R
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Thread.sleep(1000)
        installSplashScreen()
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        findViewById<TextView>(R.id.loginButton).setOnClickListener {
            performLogin()
        }

        findViewById<TextView>(R.id.newUser).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
        }
    }

    private fun performLogin() {
        val email = findViewById<EditText>(R.id.editEmail).text.toString().trim()
        val password = findViewById<EditText>(R.id.editTextPassword).text.toString().trim()

        when {
            email.isEmpty() || password.isEmpty() -> {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return
            }
            else -> {
                auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this) { task ->
                        when {
                            task.isSuccessful -> {
                                val user = auth.currentUser
                                val skipVerification = BuildConfig.DEBUG

                                when {
                                    user == null -> {
                                        Toast.makeText(this, "Login failed: User not found", Toast.LENGTH_SHORT).show()
                                    }

                                    (user.isEmailVerified || skipVerification) -> {
                                        Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
                                        startActivity(Intent(this, HomePageActivity::class.java))
                                        finish()
                                    }
                                    else -> {
                                        Toast.makeText(this,
                                            "Please verify your email first. Check your inbox.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        auth.signOut()
                                    }
                                }
                            }
                            else -> {
                                val errorMessage = task.exception?.message ?: "Unknown error occurred"
                                Log.w("Login", "signInWithEmail:failure", task.exception)
                                Toast.makeText(this, "Login failed: $errorMessage", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
            }
        }
    }
}