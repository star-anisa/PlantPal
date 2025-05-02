package com.dama.plantpal

import android.content.Intent
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.core.app.launchActivity
import androidx.test.espresso.Espresso
import androidx.test.espresso.action.ViewActions
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.dama.plantpal.activity.CameraActivity
import com.dama.plantpal.activity.PlantFormActivity
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.database.database
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.containsString
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.Thread.sleep

@RunWith(AndroidJUnit4::class)
class PlantFormSubmissionIntegrationTest {

    private lateinit var auth: FirebaseAuth
    private val testEmail = "testuser1@example.com"
    private val testPassword = "testpassword123"
    private val plantTestName = "unique plant name"

    @Before
    fun setup() {
        FirebaseApp.initializeApp(ApplicationProvider.getApplicationContext())
        auth = Firebase.auth
        auth.createUserWithEmailAndPassword(testEmail, testPassword)
        Intents.init()
        Log.d("current user", auth.currentUser.toString())
    }

    @get:Rule
    val grantPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(
        android.Manifest.permission.CAMERA,
        android.Manifest.permission.READ_EXTERNAL_STORAGE
    )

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
    fun testPlantFormSubmissionWithCamera() {
        launchActivity<PlantFormActivity>()

        Espresso.onView(ViewMatchers.withId(R.id.editNickname))
            .perform(ViewActions.typeText(plantTestName))
        Espresso.closeSoftKeyboard()
        Espresso.onView(ViewMatchers.withId(R.id.radio_indoor))
            .perform(ViewActions.click())
        Espresso.onView(ViewMatchers.withId(R.id.radio_no))
            .perform(ViewActions.click())

        Espresso.onView(ViewMatchers.withId(R.id.registerButton))
            .perform(ViewActions.click())
        Espresso.onView(withText(containsString("Take Photo")))
            .inRoot(isDialog())
            .check(matches(isDisplayed()))
            .perform(ViewActions.click())

        sleep(2000)

        Intents.intended(IntentMatchers.hasComponent(CameraActivity::class.java.name))
    }

    @Test
    fun testPlantFormSubmissionWithGallery() {
        launchActivity<PlantFormActivity>()

        Espresso.onView(ViewMatchers.withId(R.id.editNickname))
            .perform(ViewActions.typeText(plantTestName))
        Espresso.closeSoftKeyboard()
        Espresso.onView(ViewMatchers.withId(R.id.radio_indoor))
            .perform(ViewActions.click())
        Espresso.onView(ViewMatchers.withId(R.id.radio_no))
            .perform(ViewActions.click())

        Espresso.onView(ViewMatchers.withId(R.id.registerButton))
            .perform(ViewActions.click())
        sleep(2000)
        Espresso.onView(withText(containsString("Choose from Gallery")))
            .inRoot(isDialog())
            .check(matches(isDisplayed()))
            .perform(ViewActions.click())

        Intents.intended(
            allOf(
                IntentMatchers.hasAction(Intent.ACTION_PICK),
                IntentMatchers.hasType("image/*")
            )
        )
    }
}

