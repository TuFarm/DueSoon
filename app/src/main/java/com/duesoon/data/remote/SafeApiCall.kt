package com.duesoon.data.remote

import com.duesoon.data.remote.dto.ErrorBody
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

internal val apiJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/**
 * Bọc một lời gọi Retrofit và chuyển mọi exception thành [NetworkResult].
 *
 * Quy ước (có unit test, xem docs/PHAN_CONG.md):
 * - `IOException` -> [NetworkResult.NoInternet]
 * - `SocketTimeoutException` -> [NetworkResult.Timeout] (kiểm tra TRƯỚC IOException vì là lớp con)
 * - `HttpException` -> [NetworkResult.HttpError] với message đọc từ `{"detail": "..."}`
 * - còn lại -> [NetworkResult.Unknown]
 *
 * Owner: Toàn – tuần 2.
 */
suspend fun <T> safeApiCall(block: suspend () -> T): NetworkResult<T> = try {
    NetworkResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    NetworkResult.HttpError(e.code(), e.detail())
} catch (_: SocketTimeoutException) {
    NetworkResult.Timeout
} catch (_: IOException) {
    NetworkResult.NoInternet
} catch (e: Exception) {
    NetworkResult.Unknown(e)
}

// FastAPI có thể trả mảng lỗi 422 hoặc proxy trả HTML. Vẫn giữ mã HTTP khi đó.
private fun HttpException.detail(): String? = try {
    response()?.errorBody()?.use {
        apiJson.decodeFromString<ErrorBody>(it.string()).detail?.takeIf(String::isNotBlank)
    }
} catch (_: SerializationException) {
    null
} catch (_: IOException) {
    null
}
