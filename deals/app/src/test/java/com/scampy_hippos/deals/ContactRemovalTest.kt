package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.repository.SharedFilesRepository
import com.scampy_hippos.deals.data.repository.SharedNotesRepository
import com.scampy_hippos.deals.data.repository.SocialRepository
import com.scampy_hippos.deals.viewmodel.SocialUiState
import com.scampy_hippos.deals.viewmodel.SocialViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockingDetails
import org.mockito.Mockito.never
import org.mockito.Mockito.verify

/**
 * Removing a contact, and declining or cancelling a request.
 * Removing must also take back everything shared with that person - but only once the
 * friendship is actually gone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ContactRemovalTest {

    private companion object {
        const val ME = "me"
        const val FRIEND = "friend"
    }

    private val social: SocialRepository = mock(SocialRepository::class.java)
    private val sharedNotes: SharedNotesRepository = mock(SharedNotesRepository::class.java)
    private val sharedFiles: SharedFilesRepository = mock(SharedFilesRepository::class.java)
    private lateinit var vm: SocialViewModel

    // Kotlin refuses Mockito's null-returning any() for a non-null parameter; this registers the
    // same matcher but hands Kotlin a value it accepts
    private fun anyResult(): (Boolean, String?) -> Unit {
        Mockito.any<(Boolean, String?) -> Unit>()
        return { _, _ -> }
    }

    // Same Kotlin/Mockito quirk for eq() on a non-null String
    private fun eqString(value: String): String = Mockito.eq(value) ?: value

    /** Makes the repository call [method] report [success] straight away. */
    private fun repositoryReports(success: Boolean, method: String) {
        doAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            (invocation.arguments[2] as (Boolean, String?) -> Unit)(success, if (success) null else "denied")
            null
        }.`when`(social).let {
            when (method) {
                "removeFriend" -> it.removeFriend(Mockito.anyString(), Mockito.anyString(), anyResult())
                else -> it.deleteFriendRequest(Mockito.anyString(), Mockito.anyString(), anyResult())
            }
        }
    }

    private fun filesUnshareCalls() =
        mockingDetails(sharedFiles).invocations.filter { it.method.name == "unshareAllWith" }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = SocialViewModel(social, sharedNotes, sharedFiles)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ------------------------------------------------------------------ removing a contact

    @Test
    fun removingAContactUnsharesNotesAndFilesWithThem() {
        repositoryReports(success = true, method = "removeFriend")
        var removed = false

        vm.removeContact(FRIEND, currentUserId = ME) { removed = true }

        assertTrue(removed)
        verify(sharedNotes).unshareAllWith(ME, FRIEND)
        val fileCalls = filesUnshareCalls()
        assertEquals(1, fileCalls.size)
        assertEquals(listOf(ME, FRIEND), fileCalls.single().arguments.take(2))
        assertEquals(SocialUiState.Success("Contact removed."), vm.uiState.value)
    }

    @Test
    fun ifRemovalFailsNothingIsUnsharedAndTheScreenStays() {
        repositoryReports(success = false, method = "removeFriend")
        var removed = false

        vm.removeContact(FRIEND, currentUserId = ME) { removed = true }

        assertFalse(removed)
        verify(sharedNotes, never()).unshareAllWith(Mockito.anyString(), Mockito.anyString())
        assertTrue(filesUnshareCalls().isEmpty())
        assertTrue(vm.uiState.value is SocialUiState.Error)
    }

    @Test
    fun removingWhileSignedOutDoesNothing() {
        vm.removeContact(FRIEND, currentUserId = "")

        verify(social, never()).removeFriend(Mockito.anyString(), Mockito.anyString(), anyResult())
        assertTrue(vm.uiState.value is SocialUiState.Error)
    }

    // ------------------------------------------------------------------ declining / cancelling

    @Test
    fun decliningARequestSaysDeclined() {
        repositoryReports(success = true, method = "deleteFriendRequest")
        vm.deleteRequest(FRIEND, isOutgoing = false, currentUserId = ME)

        verify(social).deleteFriendRequest(eqString(ME), eqString(FRIEND), anyResult())
        assertEquals(SocialUiState.Success("Request declined."), vm.uiState.value)
    }

    @Test
    fun cancellingASentRequestSaysCancelled() {
        repositoryReports(success = true, method = "deleteFriendRequest")
        vm.deleteRequest(FRIEND, isOutgoing = true, currentUserId = ME)

        assertEquals(SocialUiState.Success("Request cancelled."), vm.uiState.value)
    }

    @Test
    fun declineOrCancelNeverUnsharesAnything() {
        repositoryReports(success = true, method = "deleteFriendRequest")
        vm.deleteRequest(FRIEND, isOutgoing = false, currentUserId = ME)

        verify(sharedNotes, never()).unshareAllWith(Mockito.anyString(), Mockito.anyString())
        assertTrue(filesUnshareCalls().isEmpty())
    }

    @Test
    fun aFailedDeclineShowsAnError() {
        repositoryReports(success = false, method = "deleteFriendRequest")
        vm.deleteRequest(FRIEND, isOutgoing = false, currentUserId = ME)

        assertTrue(vm.uiState.value is SocialUiState.Error)
    }
}
