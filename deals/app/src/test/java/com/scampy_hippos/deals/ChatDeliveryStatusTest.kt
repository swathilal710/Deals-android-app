package com.scampy_hippos.deals

import com.google.firebase.auth.FirebaseAuth
import com.scampy_hippos.deals.data.network.ConnectivityObserver
import com.scampy_hippos.deals.data.network.MessagePayload
import com.scampy_hippos.deals.data.repository.ChatRepository
import com.scampy_hippos.deals.data.repository.ChatThread
import com.scampy_hippos.deals.data.repository.SocialRepository
import com.scampy_hippos.deals.ui.messaging.deliveryStatusFor
import com.scampy_hippos.deals.ui.messaging.deliveryStatusText
import com.scampy_hippos.deals.viewmodel.ChatViewModel
import com.scampy_hippos.deals.viewmodel.MessageDeliveryStatus
import com.scampy_hippos.deals.viewmodel.MessageDeliveryStatus.SENDING
import com.scampy_hippos.deals.viewmodel.MessageDeliveryStatus.WAITING_FOR_NETWORK
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.MockedStatic
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.`when`

/**
 * The "Sending..." / "Waiting for connection" labels under your own messages that
 * haven't reached the server yet.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatDeliveryStatusTest {

    private companion object {
        // ChatViewModel falls back to this id when nobody is signed in (as in these tests)
        const val ME = "mock_user"
        const val FRIEND = "alex"
        const val OTHER_FRIEND = "sam"
    }

    // Runs coroutines straight away, so each change shows up before the next line of the test
    private val dispatcher = UnconfinedTestDispatcher()

    private val chatRepository: ChatRepository = mock(ChatRepository::class.java)
    private val connectivity: ConnectivityObserver = mock(ConnectivityObserver::class.java)
    private val isOnline = MutableStateFlow(true)

    // What Firestore would report for each chat room - tests push updates into these
    private val rooms = mutableMapOf<String, MutableSharedFlow<ChatThread>>()

    private lateinit var firebaseAuthStatic: MockedStatic<FirebaseAuth>
    private lateinit var vm: ChatViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)

        // ChatViewModel calls FirebaseAuth.getInstance(), which needs a real Firebase app - fake it
        firebaseAuthStatic = mockStatic(FirebaseAuth::class.java)
        firebaseAuthStatic.`when`<FirebaseAuth> { FirebaseAuth.getInstance() }
            .thenReturn(mock(FirebaseAuth::class.java))

        `when`(connectivity.isOnline).thenReturn(isOnline)
        `when`(chatRepository.listenToChatRoom(anyString())).thenAnswer { invocation ->
            roomFlow(invocation.getArgument(0))
        }

        vm = ChatViewModel(chatRepository, mock(SocialRepository::class.java), connectivity)
    }

    @After
    fun tearDown() {
        firebaseAuthStatic.close()
        Dispatchers.resetMain()
    }

    private fun test(body: suspend () -> Unit): TestResult = runTest(dispatcher) {
        // The statuses are only worked out while something (normally the chat screen) is watching
        backgroundScope.launch { vm.pendingMessageStatus.collect {} }
        body()
    }

    private fun roomId(friend: String) = if (ME < friend) "${ME}_$friend" else "${friend}_$ME"

    private fun roomFlow(roomId: String) = rooms.getOrPut(roomId) { MutableSharedFlow(replay = 1) }

    private fun message(id: String, from: String = ME) = MessagePayload(messageId = id, senderId = from, text = "hi")

    /** Firestore reports [messages] in the open chat with [friend]; [pending] haven't reached the server. */
    private fun report(friend: String, messages: List<MessagePayload>, pending: Set<String> = emptySet()) {
        roomFlow(roomId(friend)).tryEmit(ChatThread(messages, pending))
    }

    private val statuses: Map<String, MessageDeliveryStatus> get() = vm.pendingMessageStatus.value

    // ============================================================== ChatViewModel

    @Test
    fun noStatusesBeforeAChatIsOpened() = test {
        assertEquals(emptyMap<String, MessageDeliveryStatus>(), statuses)
    }

    @Test
    fun aPendingMessageShowsSendingWhileOnline() = test {
        vm.loadConversation(FRIEND)
        report(FRIEND, listOf(message("m1")), pending = setOf("m1"))

        assertEquals(mapOf("m1" to SENDING), statuses)
    }

    @Test
    fun aPendingMessageShowsWaitingWhileOffline() = test {
        isOnline.value = false
        vm.loadConversation(FRIEND)
        report(FRIEND, listOf(message("m1")), pending = setOf("m1"))

        assertEquals(mapOf("m1" to WAITING_FOR_NETWORK), statuses)
    }

    @Test
    fun theLabelFollowsTheConnectionAsItDropsAndReturns() = test {
        vm.loadConversation(FRIEND)
        report(FRIEND, listOf(message("m1"), message("m2")), pending = setOf("m1", "m2"))

        isOnline.value = false
        assertEquals(mapOf("m1" to WAITING_FOR_NETWORK, "m2" to WAITING_FOR_NETWORK), statuses)

        isOnline.value = true
        assertEquals(mapOf("m1" to SENDING, "m2" to SENDING), statuses)
    }

    @Test
    fun onlyMessagesStillPendingGetALabel() = test {
        vm.loadConversation(FRIEND)
        report(FRIEND, listOf(message("sent"), message("pending")), pending = setOf("pending"))

        assertEquals(mapOf("pending" to SENDING), statuses)
    }

    @Test
    fun theLabelGoesOnceTheServerHasTheMessage() = test {
        vm.loadConversation(FRIEND)
        report(FRIEND, listOf(message("m1")), pending = setOf("m1"))
        report(FRIEND, listOf(message("m1")), pending = emptySet())

        assertEquals(emptyMap<String, MessageDeliveryStatus>(), statuses)
        assertEquals(listOf("m1"), vm.messageThread.value.map { it.messageId })
    }

    @Test
    fun openingAnotherChatDropsThePreviousChatsLabels() = test {
        vm.loadConversation(FRIEND)
        report(FRIEND, listOf(message("m1")), pending = setOf("m1"))

        vm.loadConversation(OTHER_FRIEND)
        assertEquals(emptyMap<String, MessageDeliveryStatus>(), statuses)

        // ...and later updates from the old chat are ignored
        report(FRIEND, listOf(message("m1"), message("m2")), pending = setOf("m1", "m2"))
        assertEquals(emptyMap<String, MessageDeliveryStatus>(), statuses)
    }

    @Test
    fun aBrokenChatListenerDoesNotCrashOrShowLabels() = test {
        `when`(chatRepository.listenToChatRoom(anyString())).thenReturn(
            flow<ChatThread> { throw IllegalStateException("permission denied") }
        )
        vm.loadConversation(FRIEND)

        assertEquals(emptyMap<String, MessageDeliveryStatus>(), statuses)
    }

    // ============================================================== Chat screen

    @Test
    fun yourOwnPendingMessageShowsItsStatus() {
        assertEquals(SENDING, deliveryStatusFor(message("m1"), ME, mapOf("m1" to SENDING)))
    }

    @Test
    fun yourOwnSentMessageShowsItsTimeInstead() {
        assertNull(deliveryStatusFor(message("m1"), ME, emptyMap()))
    }

    @Test
    fun incomingMessagesNeverShowAStatus() {
        assertNull(deliveryStatusFor(message("m1", from = FRIEND), ME, mapOf("m1" to WAITING_FOR_NETWORK)))
    }

    @Test
    fun labelText() {
        assertEquals("Sending...", deliveryStatusText(SENDING))
        assertEquals("Waiting for connection", deliveryStatusText(WAITING_FOR_NETWORK))
    }
}
