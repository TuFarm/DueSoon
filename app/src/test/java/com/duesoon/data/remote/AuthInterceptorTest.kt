package com.duesoon.data.remote

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.duesoon.auth.AuthRepositoryImpl
import com.duesoon.auth.SessionEvent
import com.duesoon.auth.SessionManager
import com.duesoon.di.NetworkModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthInterceptorTest {
    private val store = TokenStore(object : DataStore<Preferences> {
        override val data = MutableStateFlow(emptyPreferences())
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            transform(data.value).also { data.value = it }
    })
    private val session = SessionManager(store)

    // Interceptor cuối chặn trước khi gửi ra mạng, Retrofit vẫn mã hoá và đọc JSON thật.
    private fun api(code: Int, json: String, inspect: (Request) -> Unit): ApiService {
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(store, session))
            .addInterceptor { chain ->
                inspect(chain.request())
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(code).message("Test").body(json.toResponseBody()).build()
            }
            .build()
        return NetworkModule.provideRetrofit(client).create(ApiService::class.java)
    }

    @Test
    fun `registered user is signed in only after the bearer token is saved`() = runBlocking {
        val api = api(201, """{"access_token":"new-session","token_type":"bearer","extra":true}""") {
            assertEquals("/auth/register", it.url.encodedPath)
            assertNull(it.header("Authorization"))
            val buffer = Buffer()
            it.body!!.writeTo(buffer)
            assertTrue(buffer.readUtf8().contains(""""display_name":"Toàn""""))
        }
        val result = AuthRepositoryImpl(api, store).register("toan@example.com", "abcdef", "Toàn")
        assertEquals(NetworkResult.Success(Unit), result)
        assertEquals("new-session", store.token.first())
        session.logout()
        assertNull(store.token.first())
    }

    @Test
    fun `login failure never sends or invalidates a previous token`() = runBlocking {
        store.save("previous")
        val api = api(401, """{"detail":"invalid"}""") {
            assertEquals("/auth/login", it.url.encodedPath)
            assertNull(it.header("Authorization"))
        }
        val result = AuthRepositoryImpl(api, store).login("a@example.com", "abcdef")
        assertEquals(NetworkResult.HttpError(401, "invalid"), result)
        assertEquals("previous", store.token.first())
    }

    @Test
    fun `protected request adds token and 401 signs out`() = runBlocking {
        store.save("current")
        val api = api(401, """{"detail":"expired"}""") {
            assertEquals("Bearer current", it.header("Authorization"))
        }
        assertEquals(SessionEvent.SignedIn, withTimeout(3000) { session.events.first() })
        assertEquals(NetworkResult.HttpError(401, "expired"), safeApiCall { api.me() })
        assertNull(store.token.first())
        withTimeout(3000) { session.events.first { it == SessionEvent.SignedOut } }
        Unit
    }

    @Test
    fun `late 401 for stale token cannot end new session`() = runBlocking {
        store.save("old")
        val api = api(401, "{}") {
            assertEquals("Bearer old", it.header("Authorization"))
            runBlocking { store.save("new") }
        }
        assertEquals(NetworkResult.HttpError(401, null), safeApiCall { api.me() })
        assertEquals("new", store.token.first())
    }

    @Test
    fun `blank access token never creates a session`() = runBlocking {
        val api = api(200, """{"access_token":""}""") {}
        val result = AuthRepositoryImpl(api, store).login("a@example.com", "abcdef")
        assertTrue(result is NetworkResult.Unknown)
        assertNull(store.token.first())
    }
}
