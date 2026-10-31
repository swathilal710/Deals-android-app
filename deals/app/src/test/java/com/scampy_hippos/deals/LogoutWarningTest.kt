package com.scampy_hippos.deals

import com.google.firebase.auth.FirebaseAuth
import com.scampy_hippos.deals.data.network.ConnectivityObserver
import com.scampy_hippos.deals.data.repository.AuthRepository
import com.scampy_hippos.deals.data.repository.UnsyncedChanges
import com.scampy_hippos.deals.ui.components.logoutWarningDetail
import com.scampy_hippos.deals.viewmodel.LogoutUiState
import com.scampy_hippos.deals.viewmodel.LogoutViewModel
import com.scampy_hippos.deals.viewmodel.LogoutWarning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.Mockito
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

/**
 * The warning shown before logout when messages or contact edits haven't reached the server
 * (logout wipes the phone's copy, so they'd be lost).
 */
class LogoutWarningTest {

    // ============================================================== LogoutViewModel

    private val authRepository: AuthRepository = mock(AuthRepository::class.java)
    private val connectivity: ConnectivityObserver = mock(ConnectivityObserver::class.java)

    // Mockito's any() returns null, which Kotlin refuses for a non-null parameter. This registers
    // the same matcher but hands Kotlin a value it accepts (the mock never runs it).
    private fun anyCallback(): (UnsyncedChanges) -> Unit {
        Mockito.any<(UnsyncedChanges) -> Unit>()
        return {}
    }

    // The unsynced-changes check reports back later; tests decide when, and with what
    private var reportResult: ((UnsyncedChanges) -> Unit)? = null

    private fun viewModel(online: Boolean = true): LogoutViewModel {
        `when`(connectivity.isOnlineNow()).thenReturn(online)
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            reportResult = invocation.arguments[1] as (UnsyncedChanges) -> Unit
            null
        }.`when`(authRepository).checkForUnsyncedChanges(anyLong(), anyCallback())
        return LogoutViewModel(authRepository, connectivity)
    }

    @Test
    fun nothingIsShownUntilLogoutIsRequested() {
        assertEquals(LogoutUiState(), viewModel().uiState.value)
    }

    @Test
    fun showsCheckingWhileTheCountRuns() {
        val vm = viewModel()
        vm.requestLogout()

        assertTrue(vm.uiState.value.isChecking)
        assertNull(vm.uiState.value.warning)
    }

    @Test
    fun warnsAboutUnsentMessagesAndContactEdits() {
        val vm = viewModel(online = true)
        vm.requestLogout()
        reportResult!!(UnsyncedChanges(unsentMessages = 3, unsavedContactEdits = 1))

        val state = vm.uiState.value
        assertFalse(state.isChecking)
        assertEquals(LogoutWarning(unsentMessageCount = 3, unsavedContactEditCount = 1, isOffline = false), state.warning)
        assertTrue(state.warning!!.hasUnsentWork)
    }

    @Test
    fun marksTheWarningOfflineWhenThereIsNoConnection() {
        val vm = viewModel(online = false)
        vm.requestLogout()
        reportResult!!(UnsyncedChanges(unsentMessages = 1))

        assertTrue(vm.uiState.value.warning!!.isOffline)
    }

    @Test
    fun stillAsksForConfirmationWhenEverythingHasSynced() {
        val vm = viewModel()
        vm.requestLogout()
        reportResult!!(UnsyncedChanges())

        val warning = vm.uiState.value.warning!!
        assertFalse(warning.hasUnsentWork)
    }

    @Test
    fun aSecondTapWhileCheckingDoesNotStartAnotherCheck() {
        val vm = viewModel()
        vm.requestLogout()
        vm.requestLogout()

        verify(authRepository, times(1)).checkForUnsyncedChanges(anyLong(), anyCallback())
    }

    @Test
    fun aSecondTapWhileTheDialogIsOpenDoesNothing() {
        val vm = viewModel()
        vm.requestLogout()
        reportResult!!(UnsyncedChanges(unsentMessages = 2))
        vm.requestLogout()

        verify(authRepository, times(1)).checkForUnsyncedChanges(anyLong(), anyCallback())
        assertEquals(2, vm.uiState.value.warning!!.unsentMessageCount)
    }

    @Test
    fun cancellingClosesTheDialogAndAllowsAnotherCheck() {
        val vm = viewModel()
        vm.requestLogout()
        reportResult!!(UnsyncedChanges(unsentMessages = 2))

        vm.dismiss()
        assertEquals(LogoutUiState(), vm.uiState.value)

        // Messages may have been sent in the meantime, so the next logout counts again
        vm.requestLogout()
        reportResult!!(UnsyncedChanges())
        verify(authRepository, times(2)).checkForUnsyncedChanges(anyLong(), anyCallback())
        assertEquals(0, vm.uiState.value.warning!!.unsentMessageCount)
    }

    // ============================================================== AuthRepository

    @Test
    fun signedOutUsersHaveNothingUnsynced() {
        val auth = mock(FirebaseAuth::class.java)
        `when`(auth.currentUser).thenReturn(null)

        var result: UnsyncedChanges? = null
        AuthRepository(auth).checkForUnsyncedChanges { result = it }

        assertEquals(UnsyncedChanges(), result)
        assertTrue(result!!.isEmpty)
    }

    // ============================================================== Dialog wording

    @Test
    fun noUnsyncedWorkMeansNoExtraWarningText() {
        assertNull(logoutWarningDetail(LogoutWarning()))
        assertNull(logoutWarningDetail(LogoutWarning(isOffline = true)))
    }

    @Test
    fun oneUnsentMessage() {
        assertEquals(
            "You have 1 unsent message. Logging out now will delete it.",
            logoutWarningDetail(LogoutWarning(unsentMessageCount = 1))
        )
    }

    @Test
    fun severalUnsentMessages() {
        assertEquals(
            "You have 4 unsent messages. Logging out now will delete them.",
            logoutWarningDetail(LogoutWarning(unsentMessageCount = 4))
        )
    }

    @Test
    fun contactEditsOnly() {
        assertEquals(
            "You have 1 contact edit that hasn't synced. Logging out now will delete it.",
            logoutWarningDetail(LogoutWarning(unsavedContactEditCount = 1))
        )
        assertEquals(
            "You have 2 contact edits that haven't synced. Logging out now will delete them.",
            logoutWarningDetail(LogoutWarning(unsavedContactEditCount = 2))
        )
    }

    @Test
    fun messagesAndContactEditsTogetherAreBothListed() {
        assertEquals(
            "You have 1 unsent message and 1 contact edit that hasn't synced. Logging out now will delete them.",
            logoutWarningDetail(LogoutWarning(unsentMessageCount = 1, unsavedContactEditCount = 1))
        )
    }

    @Test
    fun offlineExplainsWhyTheyHaveNotSent() {
        assertEquals(
            "You have 1 unsent message. You're offline, so it can't be sent yet. Logging out now will delete it.",
            logoutWarningDetail(LogoutWarning(unsentMessageCount = 1, isOffline = true))
        )
        assertEquals(
            "You have 3 unsent messages. You're offline, so they can't be sent yet. Logging out now will delete them.",
            logoutWarningDetail(LogoutWarning(unsentMessageCount = 3, isOffline = true))
        )
    }
}
