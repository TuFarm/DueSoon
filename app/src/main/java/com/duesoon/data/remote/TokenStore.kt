package com.duesoon.data.remote

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Token của phiên hiện tại, lưu trong DataStore riêng, ngoài vùng sao lưu của Android. */
class TokenStore(private val store: DataStore<Preferences>) {
    private val accessToken = stringPreferencesKey("access_token")

    val token: Flow<String?> = store.data
        .map { it[accessToken] }
        .catch { if (it is IOException) emit(null) else throw it }

    suspend fun save(token: String) {
        require(token.isNotBlank() && token.all { it in '!'..'~' })
        store.edit { it[accessToken] = token }
    }

    /** Kiểm tra và xoá trong cùng một giao dịch để 401 cũ không xoá phiên mới. */
    suspend fun clear(expectedToken: String? = null) {
        store.edit {
            if (expectedToken == null || it[accessToken] == expectedToken) it.remove(accessToken)
        }
    }
}
