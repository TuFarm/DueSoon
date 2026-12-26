package com.duesoon.settings

import com.duesoon.reminder.ReminderNotificationControls
import com.duesoon.reminder.ReminderWorkScheduler
import com.duesoon.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Kiểm tra cài đặt với fake, không cần WorkManager hay quyền thật của Android. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test fun loadRestoresScheduleWithoutReschedulingAnExistingJob() = runTest {
        val saved = ReminderSettings(true, 8, 30)
        val scheduler = FakeScheduler()
        val vm = SettingsViewModel(FakeRepository(saved), scheduler, FakeNotifications())

        assertEquals(saved, vm.uiState.value.settings)
        assertFalse(vm.uiState.value.isLoading)
        assertEquals(listOf(saved), scheduler.ensured)
        assertTrue(scheduler.scheduled.isEmpty())
    }

    @Test fun enableAndChangeTimeUpdateScheduleFromPersistedSettings() = runTest {
        val repository = FakeRepository()
        val scheduler = FakeScheduler()
        val vm = SettingsViewModel(repository, scheduler, FakeNotifications())

        vm.onRemindersEnabled(true)
        vm.onTimeChange(18, 45)

        assertEquals(ReminderSettings(true, 18, 45), repository.settings.value)
        assertEquals(repository.settings.value, vm.uiState.value.settings)
        assertEquals(listOf(ReminderSettings(true), ReminderSettings(true, 18, 45)), scheduler.scheduled)
    }

    @Test fun permissionDeniedPreventsEnablingAndOffersSystemSettings() = runTest {
        val repository = FakeRepository()
        val scheduler = FakeScheduler()
        val notifications = FakeNotifications(allowed = false)
        val vm = SettingsViewModel(repository, scheduler, notifications)

        vm.onRemindersEnabled(true)

        assertFalse(repository.settings.value.remindersEnabled)
        assertTrue(scheduler.scheduled.isEmpty())
        assertTrue(vm.uiState.value.openSystemSettingsAction)
        assertNotNull(vm.uiState.value.message)
    }

    @Test fun permissionRevokedWhileAwayDisablesAndClearsOnlyReminders() = runTest {
        val scheduler = FakeScheduler()
        val notifications = FakeNotifications()
        val vm = SettingsViewModel(FakeRepository(ReminderSettings(true)), scheduler, notifications)

        notifications.allowed = false
        vm.onResume()

        assertFalse(vm.uiState.value.settings.remindersEnabled)
        assertEquals(1, scheduler.cancelCount)
        assertEquals(1, notifications.clearReminderCount)
        assertEquals(0, notifications.clearAllCount)
    }

    @Test fun disablingCancelsJobsAndKeepsClassNotifications() = runTest {
        val scheduler = FakeScheduler()
        val notifications = FakeNotifications()
        val vm = SettingsViewModel(FakeRepository(ReminderSettings(true)), scheduler, notifications)

        vm.onRemindersEnabled(false)

        assertFalse(vm.uiState.value.settings.remindersEnabled)
        assertEquals(1, scheduler.cancelCount)
        assertEquals(1, notifications.clearReminderCount)
        assertEquals(0, notifications.clearAllCount)
    }

    @Test fun failedSchedulingCanBeRetriedWithoutLosingSettings() = runTest {
        val repository = FakeRepository()
        val scheduler = FakeScheduler()
        val vm = SettingsViewModel(repository, scheduler, FakeNotifications())

        scheduler.failNextSchedule = true
        vm.onRemindersEnabled(true)
        assertTrue(vm.uiState.value.retryAvailable)
        assertTrue(repository.settings.value.remindersEnabled)
        assertFalse(vm.uiState.value.isSaving)

        vm.onMessageShown()
        vm.onRetryUpdate()
        assertFalse(vm.uiState.value.retryAvailable)
        assertNull(vm.uiState.value.message)
        assertEquals(listOf(ReminderSettings(true)), scheduler.scheduled)
    }

    @Test fun testReminderWaitsForEnqueueBeforeReportingSuccess() = runTest {
        val scheduler = FakeScheduler()
        val vm = SettingsViewModel(FakeRepository(ReminderSettings(true)), scheduler, FakeNotifications())
        scheduler.enqueueGate = CompletableDeferred()

        vm.onTestReminder()
        assertTrue(vm.uiState.value.isSaving)
        assertNull(vm.uiState.value.message)
        scheduler.enqueueGate?.complete(Unit)
        testScheduler.runCurrent()

        assertFalse(vm.uiState.value.isSaving)
        assertEquals(1, scheduler.runNowCount)
        assertNotNull(vm.uiState.value.message)
    }

    @Test fun logoutDisablesWorkAndClearsAllNotifications() = runTest {
        val repository = FakeRepository(ReminderSettings(true))
        val scheduler = FakeScheduler()
        val notifications = FakeNotifications()
        val vm = SettingsViewModel(repository, scheduler, notifications)

        vm.onLogout()

        assertFalse(repository.settings.value.remindersEnabled)
        assertEquals(1, scheduler.cancelCount)
        assertEquals(1, notifications.clearAllCount)
        assertTrue(vm.uiState.value.loggedOut)
    }

    @Test fun logoutStillRequestsAuthIfCancelFails() = runTest {
        val scheduler = FakeScheduler()
        val notifications = FakeNotifications()
        val vm = SettingsViewModel(FakeRepository(ReminderSettings(true)), scheduler, notifications)
        scheduler.failCancel = true

        vm.onLogout()

        assertTrue(vm.uiState.value.loggedOut)
        assertFalse(vm.uiState.value.settings.remindersEnabled)
        assertEquals(1, notifications.clearAllCount)
        vm.onLogoutHandled()
        assertFalse(vm.uiState.value.loggedOut)
    }

    @Test fun loadScheduleFailureKeepsSettingsVisibleAndRetryable() = runTest {
        val saved = ReminderSettings(true, 9, 15)
        val scheduler = FakeScheduler().apply { failEnsure = true }
        val vm = SettingsViewModel(FakeRepository(saved), scheduler, FakeNotifications())

        assertEquals(saved, vm.uiState.value.settings)
        assertNull(vm.uiState.value.loadError)
        assertTrue(vm.uiState.value.retryAvailable)
        vm.onRetryUpdate()
        assertFalse(vm.uiState.value.retryAvailable)
    }

    private class FakeRepository(initial: ReminderSettings = ReminderSettings()) : SettingsRepository {
        override val settings = MutableStateFlow(initial)
        override suspend fun setEnabled(value: Boolean) {
            settings.value = settings.value.copy(remindersEnabled = value)
        }

        override suspend fun setTime(newHour: Int, newMinute: Int) {
            settings.value = settings.value.copy(hour = newHour, minute = newMinute)
        }
    }

    private class FakeScheduler : ReminderWorkScheduler {
        val ensured = mutableListOf<ReminderSettings>()
        val scheduled = mutableListOf<ReminderSettings>()
        var failNextSchedule = false
        var failEnsure = false
        var failCancel = false
        var cancelCount = 0
        var runNowCount = 0
        var enqueueGate: CompletableDeferred<Unit>? = null

        override suspend fun ensureScheduled(settings: ReminderSettings) {
            ensured += settings
            if (failEnsure) {
                failEnsure = false
                error("Simulated ensure failure")
            }
            if (!settings.remindersEnabled) cancel()
        }

        override suspend fun reschedule(settings: ReminderSettings) {
            if (failNextSchedule) {
                failNextSchedule = false
                error("Simulated scheduling failure")
            }
            if (settings.remindersEnabled) scheduled += settings else cancel()
        }

        override suspend fun cancel() {
            cancelCount++
            if (failCancel) error("Simulated cancellation failure")
        }

        override suspend fun runNow() {
            enqueueGate?.await()
            runNowCount++
        }
    }

    private class FakeNotifications(var allowed: Boolean = true) : ReminderNotificationControls {
        var clearReminderCount = 0
        var clearAllCount = 0

        override fun createChannels() = Unit
        override fun canNotifyReminders() = allowed
        override fun clearReminderNotifications() { clearReminderCount++ }
        override fun clearNotifications() { clearAllCount++ }
    }
}
