package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DataSourceMode
import com.example.data.repository.ChoirRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Chorale Saint Nicolas`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Chorale Saint Nicolas", appName)
    }

    @Test
    fun `demo repository enforces invite only signup and admin mutations`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ChoirRepository(context)
        assertEquals(DataSourceMode.DEMO, repo.mode)

        // Sign in as Demo Admin
        val signInRes = repo.signIn("admin@choralesaintnicolas.demo", "demo1234")
        assertTrue(signInRes.isSuccess)

        // Reject registration without valid invitation
        val badRegister = repo.registerWithInvitation(
            email = "intrus@example.com",
            inviteCode = "INVALID",
            fullName = "Intrus",
            voicePart = "Soprano",
            password = "password123"
        )
        assertTrue(badRegister.isFailure)

        // Create invitation and activate account
        val inviteRes = repo.createInvitation("nouveau@example.com", "choriste", "Basse", "Bienvenue")
        assertTrue(inviteRes.isSuccess)
        val inviteCode = inviteRes.getOrThrow().inviteCode

        val goodRegister = repo.registerWithInvitation(
            email = "nouveau@example.com",
            inviteCode = inviteCode,
            fullName = "Jean Dupont",
            voicePart = "Basse",
            password = "password123"
        )
        assertTrue(goodRegister.isSuccess)
    }
}
