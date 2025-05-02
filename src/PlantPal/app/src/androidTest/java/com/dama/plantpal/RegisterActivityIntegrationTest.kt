package com.dama.plantpal

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.espresso.action.ViewActions
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers
import androidx.test.espresso.matcher.ViewMatchers
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dama.plantpal.activity.HomePageActivity
import com.dama.plantpal.activity.LoginActivity
import com.dama.plantpal.activity.RegisterActivity
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.database.database
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Before

@RunWith(AndroidJUnit4::class)
class RegisterActivityIntegrationTest {

    private lateinit var auth: FirebaseAuth
    private val testEmail = "testuser@example.com"
    private val testUsername = "testuser"
    private val testPassword = "Testpassword123!"

    @Before
    fun setup() {
        FirebaseApp.initializeApp(ApplicationProvider.getApplicationContext())
        auth = Firebase.auth
        Intents.init()
    }

    @After
    fun cleanup() {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            val database = Firebase.database.reference
            database.child("users").child(userId).removeValue()
        }
        auth.currentUser?.delete()
        Intents.release()
    }

    @Test
    fun testSuccessfulRegistration() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), RegisterActivity::class.java)
        ActivityScenario.launch<RegisterActivity>(intent)

        Espresso.onView(ViewMatchers.withId(R.id.editUsername))
            .perform(ViewActions.typeText(testUsername))
        Espresso.closeSoftKeyboard()

        Espresso.onView(ViewMatchers.withId(R.id.editEmail))
            .perform(ViewActions.typeText(testEmail))
        Espresso.closeSoftKeyboard()

        Espresso.onView(ViewMatchers.withId(R.id.editTextPassword))
            .perform(ViewActions.typeText(testPassword))
        Espresso.closeSoftKeyboard()

        Espresso.onView(ViewMatchers.withId(R.id.editTextPassword2))
            .perform(ViewActions.typeText(testPassword))
        Espresso.closeSoftKeyboard()

        Espresso.onView(ViewMatchers.withId(R.id.registerButton))
            .perform(ViewActions.click())

        // waiting for firebase auth
        Thread.sleep(2000)

        Intents.intended(IntentMatchers.hasComponent(LoginActivity::class.java.name))

        Espresso.onView(ViewMatchers.withId(R.id.editEmail))
            .perform(ViewActions.typeText(testEmail))
        Espresso.closeSoftKeyboard()

        Espresso.onView(ViewMatchers.withId(R.id.editTextPassword))
            .perform(ViewActions.typeText(testPassword))

        Espresso.closeSoftKeyboard()
        Espresso.onView(ViewMatchers.withId(R.id.loginButton))
            .perform(ViewActions.click())

        Thread.sleep(1000)

        Intents.intended(IntentMatchers.hasComponent(HomePageActivity::class.java.name))
    }

    @Test
    fun testNavigationToLoginPage() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), RegisterActivity::class.java)
        ActivityScenario.launch<LoginActivity>(intent)
        Espresso.onView(ViewMatchers.withId(R.id.oldUser))
            .perform(ViewActions.click())

        Intents.intended(IntentMatchers.hasComponent(LoginActivity::class.java.name))
    }
}