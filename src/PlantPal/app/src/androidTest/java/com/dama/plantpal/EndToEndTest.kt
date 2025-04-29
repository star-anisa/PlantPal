package com.dama.plantpal

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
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
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin


@RunWith(AndroidJUnit4::class)
class EndToEndTest {

    private lateinit var auth: FirebaseAuth
    private val testEmail = "testuser1@example.com"
    private val testPassword = "Testpassword123!"
    private val testUsername = "TestUser"
    private val plantTestName = "unique plant name"

    @Before
    fun setup() {
        stopKoin()
        startKoin {
            modules(testAppModule)
        }
        FirebaseApp.initializeApp(ApplicationProvider.getApplicationContext())
        auth = Firebase.auth
        Intents.init()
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
        stopKoin()
        Intents.release()
    }

    @Test
    fun testPlantIdentification() {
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

        Thread.sleep(5000)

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
        Thread.sleep(100)

        Espresso.onView(ViewMatchers.withId(R.id.addPlant))
            .perform(ViewActions.click())

        Thread.sleep(100)
        Intents.intended(IntentMatchers.hasComponent(PlantFormActivity::class.java.name))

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

        Thread.sleep(2000)

        Intents.intended(IntentMatchers.hasComponent(CameraActivity::class.java.name))

        Espresso.onView(withText(containsString("Got it!")))
            .inRoot(isDialog())
            .check(matches(isDisplayed()))
            .perform(ViewActions.click())

        Espresso.onView(ViewMatchers.withId(R.id.image_capture_button))
            .perform(ViewActions.click())

        Thread.sleep(1000)

        Intents.intended(IntentMatchers.hasComponent(AssessPlantActivity::class.java.name))

        Espresso.onView(ViewMatchers.withId(R.id.yesButton))
            .perform(ViewActions.click())

        Thread.sleep(1000) // allow extra time for vari calculation

        Intents.intended(IntentMatchers.hasComponent(PlantProfileActivity::class.java.name))

        Espresso.onView(ViewMatchers.withId(R.id.reassessHealthIndexButton))
            .perform(ViewActions.scrollTo(), ViewActions.click());

        Espresso.onView(withText(containsString("Take New Photo")))
            .inRoot(isDialog())
            .check(matches(isDisplayed()))
            .perform(ViewActions.click())

        Thread.sleep(1000)

        Espresso.onView(withText(containsString("Got it!")))
            .inRoot(isDialog())
            .check(matches(isDisplayed()))
            .perform(ViewActions.click())

        Espresso.onView(ViewMatchers.withId(R.id.image_capture_button))
            .perform(ViewActions.click())

        Thread.sleep(1000)

        Intents.intended(IntentMatchers.hasComponent(PlantProfileActivity::class.java.name))

        Espresso.onView(ViewMatchers.withId(R.id.albumContainer))
            .perform(ViewActions.scrollTo(), ViewActions.click());

        Thread.sleep(5000)

    }
}



