package com.duesoon.di

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.duesoon.reminder.NotificationHelper
import com.duesoon.sync.DataStoreLastSyncStore
import com.duesoon.sync.LastSyncStore
import com.duesoon.sync.NewAssignmentNotifier
import com.duesoon.sync.SyncScheduler
import com.duesoon.sync.WorkManagerSyncScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

/** Hilt bindings for the `sync` package. */
@Module
@InstallIn(SingletonComponent::class)
object SyncModule {
    @Provides
    @Singleton
    fun provideLastSyncStore(@ApplicationContext context: Context): LastSyncStore =
        DataStoreLastSyncStore(
            PreferenceDataStoreFactory.create {
                File(context.noBackupFilesDir, "sync.preferences_pb")
            },
        )

    @Provides
    fun provideScheduler(impl: WorkManagerSyncScheduler): SyncScheduler = impl

    @Provides
    fun provideNotifier(helper: NotificationHelper): NewAssignmentNotifier =
        NewAssignmentNotifier(helper::showNewClassAssignment)
}
