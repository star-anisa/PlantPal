package com.dama.plantpal

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.runner.RunWith
import org.koin.core.component.KoinComponent
import android.view.View
import androidx.core.net.toUri
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import androidx.test.core.app.launchActivity
import androidx.test.espresso.Espresso
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions
import androidx.test.espresso.assertion.ViewAssertions
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers
import androidx.test.espresso.matcher.ViewMatchers
import androidx.test.platform.app.InstrumentationRegistry
import com.dama.plantpal.activity.HomePageActivity
import com.dama.plantpal.activity.PlantProfileActivity
import com.dama.plantpal.api.PlantApiServicesInterface
import com.dama.plantpal.api.PlantResponse
import com.dama.plantpal.api.PlantSensorDetails
import com.dama.plantpal.api.toMap
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.database
import com.google.gson.Gson
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Test
import org.koin.core.component.inject
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.hamcrest.Matcher
import java.lang.Thread.sleep

@RunWith(AndroidJUnit4::class)
class PlantProfileIntegrationTest: KoinComponent {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: DatabaseReference
    private val testEmail = "testuser1@example.com"
    private val testPassword = "testpassword123"
    private val plantApiService: PlantApiServicesInterface by inject()

    @Before
    fun setup() = runBlocking {
        stopKoin()
        startKoin {
            modules(testAppModule)
        }

        FirebaseApp.initializeApp(ApplicationProvider.getApplicationContext())
        auth = Firebase.auth
        database = Firebase.database.reference
        val authResult = auth.createUserWithEmailAndPassword(testEmail, testPassword).await()
        val userId = authResult.user?.uid

        val gson = Gson()

        val plantIdData = gson.fromJson(
            plantApiService.callPlantIdentificationAPI("mock-data"),
            PlantResponse::class.java
        ).result.classification.suggestions[0].toMap()

        val plantBookData = gson.fromJson(
            plantApiService.callPlantBookAPI("mock-data"),
            PlantSensorDetails::class.java
        ).toMap()

        val imageUrl = plantApiService.uploadImageToS3(
            InstrumentationRegistry.getInstrumentation().context.contentResolver,
            "mock".toUri(),
            "mock",
            "mock"
        )!!

        val timestamp = "16-01-2001 18:00"

        val healthUpdates = hashMapOf<String, Any>(
            "healthIndexesWithTimestamp" to mapOf(
                timestamp to "5"
            ),
            "latestHealthIndex" to mapOf(
                "value" to 5,
                "timestamp" to timestamp,
                "image" to imageUrl
            )
        )

        val galleryUpdate = hashMapOf<String, Any>(
            "imageGallery" to mapOf(
                timestamp to mapOf(
                    "url" to imageUrl,
                    "timestamp" to timestamp
                )
            )
        )

        val testPlant = hashMapOf<String, Any>().apply {
            putAll(plantBookData)
            putAll(plantIdData)
            putAll(healthUpdates)
            putAll(galleryUpdate)
            putAll(
                hashMapOf(
                    "favorite" to "no",
                    "type" to "indoor",
                    "image" to imageUrl,
                )
            )
        }

        database.child("users").child(userId!!)
            .child("plants").child("TestPlant")
            .setValue(testPlant).await()

        Intents.init()
    }

    @After
    fun cleanup() = runBlocking {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            val database = Firebase.database.reference
            database.child("users").child(userId).removeValue()
        }
        auth.currentUser?.delete()?.await()
        Intents.release()
    }

    @Test
    fun testPlantDataExists(){
        launchActivity<HomePageActivity>()
        sleep(1000)
        Espresso.onView(ViewMatchers.withId(R.id.gridRecyclerView))
            .perform(ViewActions.actionWithAssertions(clickItemWithId(0)))
        sleep(1000)

        Intents.intended(IntentMatchers.hasComponent(PlantProfileActivity::class.java.name))
        Espresso.onView(ViewMatchers.withId(R.id.plantNickname))
            .check(ViewAssertions.matches(ViewMatchers.withText("TestPlant")))

        Espresso.onView(ViewMatchers.withId(R.id.backButton))
            .perform(ViewActions.click())
        Intents.intended(IntentMatchers.hasComponent(HomePageActivity::class.java.name))
    }
}

// code for performing actions on recycler views adapted from: https://www.maskaravivek.com/post/working-with-recycler-views-in-espresso-tests/
fun clickItemWithId(id: Int): ViewAction {
    return object : ViewAction {
        override fun getConstraints(): Matcher<View>? {
            return ViewMatchers.isAssignableFrom(RecyclerView::class.java)
        }

        override fun getDescription(): String {
            return "Click on a child view with specified id."
        }

        override fun perform(uiController: UiController, view: View) {
            val recyclerView = view as RecyclerView
            val viewHolder = recyclerView.findViewHolderForAdapterPosition(id)
            viewHolder?.itemView?.performClick()
        }
    }
}