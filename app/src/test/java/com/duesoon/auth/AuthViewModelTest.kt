package com.duesoon.auth

import com.duesoon.R
import com.duesoon.data.remote.NetworkResult
import com.duesoon.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val repository = RecordingRepository()
    private val model by lazy { AuthViewModel(repository) }
    private val state get() = model.uiState.value

    @Test
    fun `invalid emails never call the API`() = runTest {
        model.onPasswordChange("abcdef")
        for (invalid in listOf("", "a@", "a@b", "a b@test.com", "a..b@test.com", "@test.com")) {
            model.onEmailChange(invalid)
            model.onLogin()
            assertEquals(R.string.auth_invalid_email, state.emailError)
            assertFalse(state.isLoading)
        }
        assertEquals(0, repository.calls)
    }

    @Test
    fun `short password blocks both forms and editing clears error`() = runTest {
        model.onEmailChange("a@example.com")
        model.onNameChange("Toàn")
        model.onPasswordChange("12345")
        model.onLogin()
        assertEquals(R.string.auth_invalid_password, state.passwordError)
        model.onRegister()
        assertEquals(R.string.auth_invalid_password, state.passwordError)
        assertEquals(0, repository.calls)
        model.onPasswordChange("123456")
        assertNull(state.passwordError)
    }

    @Test
    fun `registration validates display name and only trims name and email`() = runTest {
        model.onEmailChange(" a+b@example.edu.vn ")
        model.onPasswordChange(" abcde ")
        for (invalid in listOf("   ", "a".repeat(101))) {
            model.onNameChange(invalid)
            model.onRegister()
            assertEquals(R.string.auth_invalid_name, state.nameError)
        }
        assertEquals(0, repository.calls)
        model.onNameChange(" Toàn ")
        model.onRegister()
        assertEquals(listOf("a+b@example.edu.vn", " abcde ", "Toàn"), repository.arguments)
        assertTrue(state.isAuthenticated)
        assertEquals("", state.password)
    }

    @Test
    fun `wrong password and duplicate email have distinct messages`() = runTest {
        fill()
        repository.result = NetworkResult.HttpError(401, null)
        model.onLogin()
        assertEquals(R.string.auth_invalid_credentials, state.message?.textRes)
        assertFalse(state.message!!.retryable)
        model.onNameChange("Toàn")
        repository.result = NetworkResult.HttpError(409, null)
        model.onRegister()
        assertEquals(R.string.auth_duplicate_email, state.message?.textRes)
        assertFalse(state.isAuthenticated)
    }

    @Test
    fun `retry retains form and double tap only starts one request`() = runTest {
        fill()
        val pending = CompletableDeferred<Unit>()
        repository.waitFor = pending
        repository.result = NetworkResult.Timeout
        model.onLogin()
        model.onLogin()
        assertEquals(1, repository.calls)
        assertTrue(state.isLoading)
        pending.complete(Unit)
        assertFalse(state.isLoading)
        assertTrue(state.message!!.retryable)
        assertEquals("abcdef", state.password)
        model.onMessageShown()
        assertNull(state.message)
        repository.result = NetworkResult.Success(Unit)
        model.onLogin()
        assertEquals(2, repository.calls)
        assertTrue(state.isAuthenticated)
    }

    private fun fill() {
        model.onEmailChange("a@example.com")
        model.onPasswordChange("abcdef")
    }

    private class RecordingRepository : AuthRepository {
        var calls = 0
        var arguments = emptyList<String>()
        var waitFor: CompletableDeferred<Unit>? = null
        var result: NetworkResult<Unit> = NetworkResult.Success(Unit)

        override suspend fun login(email: String, password: String): NetworkResult<Unit> {
            calls++
            arguments = listOf(email, password)
            waitFor?.await()
            return result
        }

        override suspend fun register(email: String, password: String, displayName: String): NetworkResult<Unit> {
            calls++
            arguments = listOf(email, password, displayName)
            return result
        }
    }
}
