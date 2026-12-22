package com.duesoon.data.remote

import com.duesoon.auth.SessionManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/** Interceptor đồng bộ chạy trên luồng OkHttp của các hàm suspend Retrofit. */
class AuthInterceptor @Inject constructor(
    private val tokens: TokenStore,
    private val session: SessionManager,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        if (path.startsWith("/auth/") || path == "/health") return chain.proceed(request)

        val token = runBlocking { tokens.token.first() } ?: return chain.proceed(request)
        val authenticated = request.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        val response = chain.proceed(authenticated)
        if (response.code == 401) {
            try {
                runBlocking { session.onUnauthorized(token) }
            } catch (e: java.io.IOException) {
                response.close()
                throw e
            }
        }
        return response
    }
}
