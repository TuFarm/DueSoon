package com.duesoon.data.remote

/**
 * Kết quả của một lần gọi API. Mọi lời gọi mạng đi qua `safeApiCall` và trả về kiểu này,
 * nên ViewModel không bao giờ phải try/catch exception mạng.
 *
 * Owner: Toàn.
 */
sealed interface NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>

    /** Server trả mã lỗi HTTP. [message] lấy từ body `{"detail": "..."}` nếu có. */
    data class HttpError(val code: Int, val message: String?) : NetworkResult<Nothing>

    /** Không có kết nối mạng (IOException). */
    data object NoInternet : NetworkResult<Nothing>

    /** Hết thời gian chờ (SocketTimeoutException). */
    data object Timeout : NetworkResult<Nothing>

    /** Lỗi khác không xác định. */
    data class Unknown(val throwable: Throwable) : NetworkResult<Nothing>
}
