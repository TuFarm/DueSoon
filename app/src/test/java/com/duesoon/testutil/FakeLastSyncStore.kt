package com.duesoon.testutil

import com.duesoon.sync.LastSyncStore

/** In-memory [LastSyncStore] for unit tests. */
class FakeLastSyncStore : LastSyncStore {
    private var since: String? = null
    private var owner: String? = null
    private var courses = emptySet<String>()

    override suspend fun read() = since

    override suspend fun write(value: String) {
        since = value
    }

    override suspend fun readOwner() = owner

    override suspend fun writeOwner(userId: String) {
        owner = userId
    }

    override suspend fun readKnownCourses() = courses

    override suspend fun writeKnownCourses(ids: Set<String>) {
        courses = ids
    }

    private var signedOut: Set<String>? = null

    override suspend fun readSignedOutIds() = signedOut

    override suspend fun writeSignedOutIds(ids: Set<String>) {
        signedOut = ids
    }

    override suspend fun reset() {
        since = null
        courses = emptySet()
    }
}
