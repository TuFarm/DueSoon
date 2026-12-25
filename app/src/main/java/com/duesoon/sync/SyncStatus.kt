package com.duesoon.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Sync state for the UI to show. */
enum class SyncStatus { IDLE, SYNCING, FAILED }

/** The UI reads [syncStatus]; only [SyncEngine] writes it. */
@Singleton
class SyncStatusHolder @Inject constructor() {
    private val state = MutableStateFlow(SyncStatus.IDLE)
    val syncStatus: StateFlow<SyncStatus> = state.asStateFlow()

    fun set(status: SyncStatus) {
        state.value = status
    }
}
