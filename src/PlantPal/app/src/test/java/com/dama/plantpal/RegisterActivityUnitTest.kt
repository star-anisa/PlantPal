import android.app.Application
import android.content.Context
import android.content.Intent
import android.widget.EditText
import androidx.test.core.app.ActivityScenario
import com.google.firebase.FirebaseApp
import androidx.test.core.app.ApplicationProvider
import com.dama.plantpal.RegisterActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.AuthResult
import com.google.android.gms.tasks.Task
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.*
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [33])
class RegisterActivityTest {

    private lateinit var mockAuth: FirebaseAuth
    private lateinit var scenario: ActivityScenario<RegisterActivity>

    @Before
    fun setup() {
        FirebaseApp.initializeApp(ApplicationProvider.getApplicationContext<Context>())

        // Initialize the mock authentication instance
        mockAuth = mock(FirebaseAuth::class.java)

        // Mock Task<AuthResult>
        val mockTask: Task<AuthResult> = mock(Task::class.java) as Task<AuthResult>

        `when`(mockAuth.createUserWithEmailAndPassword(any(), any())).thenReturn(mockTask)
        `when`(mockTask.isSuccessful).thenReturn(false)
        `when`(mockTask.result).thenReturn(mock(AuthResult::class.java))

        scenario = ActivityScenario.launch(RegisterActivity::class.java)
    }

    @After
    fun tearDown() {
        scenario.close()
    }

    @Test
    fun testPasswordsDoNotMatch() {
        scenario.onActivity { activity ->
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editEmail).setText("test@example.com")
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editTextPassword).setText("password123")
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editTextPassword2).setText("differentPassword")

            activity.performRegistration()

            assert(activity.toastMessage == "Passwords do not match. Please try again.")
        }
    }

    @Test
    fun testEmptyEmailTest() {
        scenario.onActivity { activity ->
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editEmail).setText(" ")
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editTextPassword).setText("password123")
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editTextPassword2).setText("password123")

            activity.performRegistration()

            assert(activity.toastMessage == "Please fill in all fields")
        }
    }

    @Test
    fun testEmptyPasswordTest() {
        scenario.onActivity { activity ->
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editEmail).setText("test@example.com")
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editTextPassword).setText(" ")
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editTextPassword2).setText("password123")

            activity.performRegistration()
        }
    }

    @Test
    fun testEmptyPasswordConfirmationTest() {
        scenario.onActivity { activity ->
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editEmail).setText("test@example.com")
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editTextPassword).setText("password123")
            activity.findViewById<EditText>(com.dama.plantpal.R.id.editTextPassword2).setText("")

            activity.performRegistration()

            assert(activity.toastMessage == "Please fill in all fields")
        }
    }
}

