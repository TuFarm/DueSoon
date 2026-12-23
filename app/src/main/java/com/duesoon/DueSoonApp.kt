package com.duesoon

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.duesoon.auth.SessionEvent
import com.duesoon.auth.SessionManager
import com.duesoon.sync.SyncEngine
import com.duesoon.sync.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application class của DueSoon. Hilt dựng dependency graph tại đây.
 *
 * Implement [Configuration.Provider] để WorkManager tạo được các worker có `@HiltWorker`
 * (SyncWorker của Trí, ReminderWorker của Đăng). Khởi tạo WorkManager mặc định đã bị
 * tắt trong AndroidManifest.xml.
 *
 * Owner: Trí.
 */
@HiltAndroidApp
class DueSoonApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var syncScheduler: SyncScheduler

    @Inject
    lateinit var syncEngine: SyncEngine

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        syncScheduler.schedulePeriodic()
        // Do not wait for the periodic run. `events` replays, so this also syncs on app start.
        appScope.launch {
            sessionManager.events.collect {
                when (it) {
                    SessionEvent.SignedIn -> syncScheduler.syncNow()
                    SessionEvent.SignedOut -> syncEngine.onSignedOut()
                }
            }
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
