package com.duesoon

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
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

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
