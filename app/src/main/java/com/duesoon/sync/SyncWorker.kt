package com.duesoon.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Runs [SyncEngine] in the background through WorkManager. */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val engine: SyncEngine,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = when (engine.sync()) {
        SyncOutcome.RETRY -> Result.retry()
        // A failed work would also fail the syncs appended after it, so FAILED returns success.
        SyncOutcome.SUCCESS, SyncOutcome.FAILED -> Result.success()
    }

    companion object {
        const val UNIQUE_NAME_ONE_TIME = "sync_one_time"
        const val UNIQUE_NAME_PERIODIC = "sync_periodic"
    }
}
