package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SessionManager
import com.example.data.local.TagwatDatabase
import com.example.data.repository.AuthAndStorageRepository
import com.example.data.repository.AuthResult
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: TagwatDatabase
    private lateinit var repo: AuthAndStorageRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, TagwatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = AuthAndStorageRepository(context, db, SessionManager(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches TAGWAT AI SOFT`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("TAGWAT AI SOFT", appName)
    }

    @Test
    fun `password hashing uses unique salt and verifies accurately`() {
        val hash1 = PasswordHasher.hashPassword("Secret123!")
        val hash2 = PasswordHasher.hashPassword("Secret123!")
        assertNotEquals(hash1.saltBase64, hash2.saltBase64)
        assertNotEquals(hash1.hashBase64, hash2.hashBase64)
        assertTrue(PasswordHasher.verifyPassword("Secret123!", hash1.hashBase64, hash1.saltBase64))
        assertFalse(PasswordHasher.verifyPassword("WrongPass!", hash1.hashBase64, hash1.saltBase64))
    }

    @Test
    fun `registration enforces uniqueness and isolates user projects`() = runBlocking {
        val reg1 = repo.register("CreatorOne", "pass1234", "pass1234", persistentLogin = true)
        assertTrue(reg1 is AuthResult.Success)
        val user1 = (reg1 as AuthResult.Success).user

        val dup = repo.register("creatorone", "pass1234", "pass1234", persistentLogin = true)
        assertTrue(dup is AuthResult.Error)

        val reg2 = repo.register("CreatorTwo", "pass5678", "pass5678", persistentLogin = false)
        assertTrue(reg2 is AuthResult.Success)
        val user2 = (reg2 as AuthResult.Success).user

        repo.saveProject(user1.id, "Sci-Fi Trailer", "AI Video", "Summary", "Content")
        val user1Projects = repo.observeProjects(user1.id).first()
        val user2Projects = repo.observeProjects(user2.id).first()
        assertEquals(1, user1Projects.size)
        assertEquals(0, user2Projects.size)

        val badLogin = repo.login("CreatorOne", "wrongpass", true)
        assertTrue(badLogin is AuthResult.Error)
        assertEquals("Incorrect username or password. Please try again.", (badLogin as AuthResult.Error).message)

        val changeRes = repo.changePassword(user1.id, "pass1234", "newpass99", "newpass99")
        assertTrue(changeRes.isSuccess)
        val goodLogin = repo.login("CreatorOne", "newpass99", true)
        assertTrue(goodLogin is AuthResult.Success)

        val delRes = repo.deleteAccount(user1.id, "newpass99")
        assertTrue(delRes.isSuccess)
        assertEquals(0, repo.observeProjects(user1.id).first().size)
    }
}
