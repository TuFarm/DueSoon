package com.duesoon.sync

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first

/** What sync remembers between runs about the data on this device. */
interface LastSyncStore {
    /** The `since` value for the next pull. */
    suspend fun read(): String?
    suspend fun write(value: String)

    /** Id of the user the local data belongs to. */
    suspend fun readOwner(): String?
    suspend fun writeOwner(userId: String)

    /** Classes the user was already in at the last successful sync. */
    suspend fun readKnownCourses(): Set<String>
    suspend fun writeKnownCourses(ids: Set<String>)

    /** Rows that were on the device at the last sign-out; `null` if never recorded. */
    suspend fun readSignedOutIds(): Set<String>?
    suspend fun writeSignedOutIds(ids: Set<String>)

    /** Forgets the cursor and the known classes, so the next pull starts from scratch. */
    suspend fun reset()
}

/** [LastSyncStore] backed by DataStore. */
class DataStoreLastSyncStore(private val store: DataStore<Preferences>) : LastSyncStore {
    private val lastSyncAt = stringPreferencesKey("last_sync_at")
    private val owner = stringPreferencesKey("owner_id")
    private val knownCourses = stringSetPreferencesKey("known_course_ids")
    private val signedOutIds = stringSetPreferencesKey("signed_out_ids")

    override suspend fun read(): String? = store.data.first()[lastSyncAt]

    override suspend fun write(value: String) {
        store.edit { it[lastSyncAt] = value }
    }

    override suspend fun readOwner(): String? = store.data.first()[owner]

    override suspend fun writeOwner(userId: String) {
        store.edit { it[owner] = userId }
    }

    override suspend fun readKnownCourses(): Set<String> =
        store.data.first()[knownCourses].orEmpty()

    override suspend fun writeKnownCourses(ids: Set<String>) {
        store.edit { it[knownCourses] = ids }
    }

    override suspend fun readSignedOutIds(): Set<String>? = store.data.first()[signedOutIds]

    override suspend fun writeSignedOutIds(ids: Set<String>) {
        store.edit { it[signedOutIds] = ids }
    }

    override suspend fun reset() {
        store.edit {
            it.remove(lastSyncAt)
            it.remove(knownCourses)
        }
    }
}
