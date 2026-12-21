package com.duesoon.auth

import com.duesoon.data.remote.ApiService
import com.duesoon.data.remote.NetworkResult
import com.duesoon.data.remote.TokenStore
import com.duesoon.data.remote.dto.LoginRequest
import com.duesoon.data.remote.dto.RegisterRequest
import com.duesoon.data.remote.dto.TokenResponse
import com.duesoon.data.remote.safeApiCall
import java.io.IOException
import javax.inject.Inject

/** Thành công khi phiên đăng nhập đã được lưu trên thiết bị. */
interface AuthRepository {
    suspend fun login(email: String, password: String): NetworkResult<Unit>
    suspend fun register(email: String, password: String, displayName: String): NetworkResult<Unit>
}

/** Dùng cùng một quy trình lưu token cho đăng ký và đăng nhập. */
class AuthRepositoryImpl @Inject constructor(
    private val api: ApiService,
    private val tokens: TokenStore,
) : AuthRepository {
    override suspend fun login(email: String, password: String) = authenticate {
        api.login(LoginRequest(email, password))
    }

    override suspend fun register(email: String, password: String, displayName: String) = authenticate {
        api.register(RegisterRequest(email, password, displayName))
    }

    private suspend fun authenticate(request: suspend () -> TokenResponse): NetworkResult<Unit> =
        safeApiCall {
            val response = request()
            require(response.tokenType.equals("bearer", ignoreCase = true))
            try {
                tokens.save(response.accessToken)
            } catch (e: IOException) {
                // Không báo mất mạng khi ghi DataStore thất bại.
                throw IllegalStateException("Không thể lưu phiên đăng nhập", e)
            }
        }
}
