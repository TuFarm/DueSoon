package com.duesoon.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.duesoon.data.remote.TokenStore
import com.duesoon.reminder.NotificationHelper
import com.duesoon.reminder.ReminderNotificationControls
import com.duesoon.reminder.ReminderScheduler
import com.duesoon.reminder.ReminderWorkScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private val Context.reminderDataStore by preferencesDataStore(name = "reminder_settings")

/** Cài đặt nhắc nhở lưu trên thiết bị; mặc định tắt cho tới khi được cấp quyền. */
data class ReminderSettings(
    val remindersEnabled: Boolean = false,
    val hour: Int = 8,
    val minute: Int = 0,
)

/** Hợp đồng cài đặt dùng chung cho ViewModel và ReminderWorker. */
interface SettingsRepository {
    val settings: Flow<ReminderSettings>
    suspend fun setEnabled(value: Boolean)
    suspend fun setTime(newHour: Int, newMinute: Int)
}

/** Preferences DataStore là nguồn dữ liệu duy nhất cho cài đặt nhắc nhở. */
@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
    private val tokens: TokenStore,
) : SettingsRepository {
    private val store = context.reminderDataStore
    private val enabled = booleanPreferencesKey("reminders_enabled")
    private val hour = intPreferencesKey("reminder_hour")
    private val minute = intPreferencesKey("reminder_minute")

    private val session = stringPreferencesKey("reminder_session")

    override val settings: Flow<ReminderSettings> = combine(store.data, tokens.token) { preferences, token ->
        ReminderSettings(
            // Phiên mới không được thừa hưởng quyền nhắc của phiên cũ.
            remindersEnabled = reminderEnabledForSession(preferences[enabled] == true, preferences[session], token),
            hour = (preferences[hour] ?: 8).coerceIn(0, 23),
            minute = (preferences[minute] ?: 0).coerceIn(0, 59),
        )
    }

    override suspend fun setEnabled(value: Boolean) {
        val sessionKey = if (value) reminderSessionKey(tokens.token.first())
            ?: error("No active session") else null
        store.edit {
            it[enabled] = value
            if (sessionKey == null) it.remove(session) else it[session] = sessionKey
        }
    }

    override suspend fun setTime(newHour: Int, newMinute: Int) {
        require(newHour in 0..23 && newMinute in 0..59)
        store.edit {
            it[hour] = newHour
            it[minute] = newMinute
        }
    }
}


/** Hilt cung cấp interface mà không cần sửa module chung của Trí. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsRepositoryModule {
    @Binds
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    abstract fun bindReminderScheduler(impl: ReminderScheduler): ReminderWorkScheduler

    @Binds
    abstract fun bindReminderNotificationControls(impl: NotificationHelper): ReminderNotificationControls
}
