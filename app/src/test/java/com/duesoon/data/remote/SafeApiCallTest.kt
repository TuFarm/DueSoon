package com.duesoon.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

class SafeApiCallTest {
    @Test
    fun `success returns the response and no-content preserves Unit`() = runTest {
        assertEquals(NetworkResult.Success("ok"), safeApiCall { "ok" })
        assertEquals(NetworkResult.Success(Unit), safeApiCall { Unit })
    }

    @Test
    fun `IO error means no internet`() = runTest {
        assertSame(NetworkResult.NoInternet, safeApiCall { throw IOException() })
    }

    @Test
    fun `socket timeout takes priority over IO error`() = runTest {
        assertSame(NetworkResult.Timeout, safeApiCall { throw SocketTimeoutException() })
    }

    @Test
    fun `401 preserves FastAPI detail and ignores extra keys`() = runTest {
        val result = safeApiCall { failHttp(401, """{"detail":"Sai mật khẩu","extra":1}""") }
        assertEquals(NetworkResult.HttpError(401, "Sai mật khẩu"), result)
    }

    @Test
    fun `non-string detail or malformed body keeps HTTP status`() = runTest {
        for (body in listOf("", "<html>", """{"detail":[{"msg":"invalid"}]}""")) {
            val error = safeApiCall { failHttp(422, body) } as NetworkResult.HttpError
            assertEquals(422, error.code)
            assertNull(error.message)
        }
    }

    @Test
    fun `unknown errors retain cause`() = runTest {
        val cause = IllegalArgumentException()
        assertEquals(NetworkResult.Unknown(cause), safeApiCall { throw cause })
    }

    @Test(expected = CancellationException::class)
    fun `cancellation propagates`() = runTest {
        safeApiCall { throw CancellationException() }
        Unit
    }

    private fun failHttp(code: Int, body: String): Nothing =
        throw HttpException(Response.error<Unit>(code, body.toResponseBody()))
}
