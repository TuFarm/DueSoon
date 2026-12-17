package com.duesoon.data.remote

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
suspend fun <T> safeApiCall(block: suspend () -> T): NetworkResult<T> {
    TODO("Toàn – tuần 2: cài đặt safeApiCall + SafeApiCallTest")
}
