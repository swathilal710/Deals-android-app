package com.scampy_hippos.deals

import com.google.firebase.firestore.FirebaseFirestoreException
import com.scampy_hippos.deals.data.model.ContactItem
import com.scampy_hippos.deals.data.network.LocationPayload
import com.scampy_hippos.deals.data.repository.LocationRepository
import com.scampy_hippos.deals.ui.location.contactsForMap
import com.scampy_hippos.deals.ui.location.mapSharingSummary
import com.scampy_hippos.deals.viewmodel.ContactsMapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock

/** The Safety Net map: whose pins appear, and the text around them. */
@OptIn(ExperimentalCoroutinesApi::class)
class ContactsMapTest {

    private val dispatcher = StandardTestDispatcher()
    private val testScope = TestScope(dispatcher)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    // Listeners in these tests stay open, like Firestore's, until the view model stops them.
    // The clock is driven by hand (runCurrent / advanceTimeBy) so the retry loop never runs away.

    private fun location(uid: String, lat: Double = 53.5) =
        LocationPayload(userId = uid, latitude = lat, longitude = -113.4, timestamp = 1L)

    private fun denied(): Nothing =
        throw mock(FirebaseFirestoreException::class.java) // stands in for PERMISSION_DENIED

    /** A view model whose listeners come from [sources] (contact id -> location updates). */
    private fun viewModel(sources: (String) -> Flow<LocationPayload?>) =
        ContactsMapViewModel(mock(LocationRepository::class.java)).apply { listenToLocation = sources }

    @Test
    fun `contacts sharing with me appear, others don't`() {
        val vm = viewModel { id ->
            flow {
                if (id == "sam") emit(location("sam")) else denied()
                awaitCancellation()
            }
        }
        vm.trackContacts(setOf("sam", "eve"))
        testScope.runCurrent()

        assertEquals(setOf("sam"), vm.contactLocations.value.keys)
        vm.stopTracking()
    }

    @Test
    fun `a contact who stops sharing disappears`() {
        val updates = MutableSharedFlow<LocationPayload?>(extraBufferCapacity = 8)
        val vm = viewModel { updates }
        vm.trackContacts(setOf("sam"))
        testScope.runCurrent()

        updates.tryEmit(location("sam"))
        testScope.runCurrent()
        assertEquals(setOf("sam"), vm.contactLocations.value.keys)

        updates.tryEmit(null) // their location document was deleted
        testScope.runCurrent()
        assertEquals(emptySet<String>(), vm.contactLocations.value.keys)
        vm.stopTracking()
    }

    @Test
    fun `pins move as new locations arrive`() {
        val updates = MutableSharedFlow<LocationPayload?>(extraBufferCapacity = 8)
        val vm = viewModel { updates }
        vm.trackContacts(setOf("sam"))
        testScope.runCurrent()

        updates.tryEmit(location("sam", lat = 53.5))
        updates.tryEmit(location("sam", lat = 53.6))
        testScope.runCurrent()
        assertEquals(53.6, vm.contactLocations.value.getValue("sam").latitude, 0.0)
        vm.stopTracking()
    }

    @Test
    fun `someone who ticks me while the map is open shows up on the next retry`() {
        var allowed = false
        val vm = viewModel { flow { if (allowed) emit(location("sam")) else denied(); awaitCancellation() } }
        vm.trackContacts(setOf("sam"))
        testScope.runCurrent()
        assertEquals(emptySet<String>(), vm.contactLocations.value.keys)

        allowed = true
        testScope.advanceTimeBy(ContactsMapViewModel.RETRY_DELAY_MILLIS + 1)
        testScope.runCurrent()
        assertEquals(setOf("sam"), vm.contactLocations.value.keys)
        vm.stopTracking()
    }

    @Test
    fun `removing a contact takes their pin off and stops listening`() {
        val listened = mutableListOf<String>()
        val vm = viewModel { id -> listened += id; flow { emit(location(id)); awaitCancellation() } }
        vm.trackContacts(setOf("sam", "alex"))
        testScope.runCurrent()
        vm.trackContacts(setOf("alex"))
        testScope.runCurrent()

        assertEquals(setOf("alex"), vm.contactLocations.value.keys)
        assertEquals(listOf("sam", "alex"), listened.sorted().reversed()) // each listened to once
        vm.stopTracking()
    }

    @Test
    fun `closing the map clears every pin`() {
        val vm = viewModel { id -> flow { emit(location(id)); awaitCancellation() } }
        vm.trackContacts(setOf("sam", "alex"))
        testScope.runCurrent()

        vm.stopTracking()
        assertEquals(emptyMap<String, LocationPayload>(), vm.contactLocations.value)
    }

    @Test
    fun `contacts sharing with me are listed first, in their usual order`() {
        val contacts = listOf("a", "b", "c", "d").map { ContactItem(id = it, username = it) }
        assertEquals(listOf("b", "d", "a", "c"), contactsForMap(contacts, setOf("d", "b")).map { it.id })
    }

    @Test
    fun `the header sums up who is sharing`() {
        assertEquals("Add trusted contacts to see them here", mapSharingSummary(0, 0))
        assertEquals("None of your contacts are sharing with you right now", mapSharingSummary(0, 3))
        assertEquals("1 of 1 contact sharing with you", mapSharingSummary(1, 1))
        assertEquals("2 of 5 contacts sharing with you", mapSharingSummary(2, 5))
    }
}
