package com.scampy_hippos.deals.data.helper

// ============================================================================
// HELPER CHAT CONTENT
// Everything the scripted helper can say. To add a topic, add a HelperTopic to helperTopics:
//  - keywords: words or short phrases someone might type. A phrase matches when all of its words
//    appear (any order, small typos allowed); longer phrases count for more.
//  - answer: plain text. Only state what the app really does, and only use phone numbers that are
//    already in the app (Resources / curated shelters), so nothing here can be made up.
//  - buttons: screens to open, numbers to call, or other topics to ask about.
// Add sample questions for a new topic to HelperMatcherTest so changes can't break it.
// ============================================================================

/** Screens the helper can open. DealsAppNavigation maps each to a real screen. */
enum class HelperDestination {
    SAFETY_NET,
    SAFETY_MAP,
    FIND_SHELTER,
    RESOURCES,
    TRUSTED_CONTACTS,
    MESSAGES,
    DOCUMENTS,
    NOTES,
    FUNDS,
    SAFETY_PLANNING,
    TUTORIAL
}

sealed interface HelperAction {
    data class Open(val destination: HelperDestination) : HelperAction
    /** Opens the phone app with the number filled in - nothing is dialled until the person presses call. */
    data class Call(val phone: String) : HelperAction
    /** Asks the helper about another topic, as if the person had typed it. */
    data class Ask(val topicId: String) : HelperAction
}

data class HelperButton(val label: String, val action: HelperAction)

data class HelperTopic(
    val id: String,
    /** Shown on "Did you mean..." and menu buttons */
    val title: String,
    val keywords: List<String>,
    val answer: String,
    val buttons: List<HelperButton> = emptyList(),
    /** Greetings and thanks - only used when no other topic matches */
    val smallTalk: Boolean = false
)

// Numbers already listed in the app's Resources and curated shelter list
const val EMERGENCY_NUMBER = "911"
const val ALBERTA_FAMILY_VIOLENCE_LINE = "310-1818"
const val ALBERTA_SHELTER_LINE = "1-866-331-3933"

private fun open(label: String, destination: HelperDestination) = HelperButton(label, HelperAction.Open(destination))
private fun call(label: String, phone: String) = HelperButton(label, HelperAction.Call(phone))
private fun ask(label: String, topicId: String) = HelperButton(label, HelperAction.Ask(topicId))

/** Shown first, ahead of any other answer, whenever a message suggests someone may be in danger. */
val emergencyTopic = HelperTopic(
    id = "emergency",
    title = "I'm in danger",
    keywords = emptyList(), // matched by HelperMatcher's danger words, not by score
    answer = "If you are in danger right now, call 911.\n\n" +
        "Alberta's Family Violence Info Line is free, 24/7 and available in over 170 languages: 310-1818.\n" +
        "The Alberta shelter line connects you to the nearest women's shelter: 1-866-331-3933.\n\n" +
        "You can leave this app fast with the X button at the bottom of the home screen.",
    buttons = listOf(
        call("Call 911", EMERGENCY_NUMBER),
        call("Call 310-1818", ALBERTA_FAMILY_VIOLENCE_LINE),
        call("Call a shelter", ALBERTA_SHELTER_LINE)
    )
)

val helperTopics: List<HelperTopic> = listOf(
    HelperTopic(
        id = "what_can_you_do",
        title = "What can you help with?",
        keywords = listOf("help", "hello", "hi", "hey", "menu", "options", "what can you do", "start", "topics"),
        answer = "I can help you find your way around the app and get support. Tap a topic or type a question.",
        buttons = listOf(
            ask("Share my location", "share_location"),
            ask("Find a shelter", "find_shelter"),
            ask("Leave the app quickly", "quick_exit"),
            ask("Talk to someone", "talk_to_someone"),
            ask("Make a safety plan", "safety_plan"),
            ask("Add a trusted contact", "add_contact")
        ),
        smallTalk = true
    ),
    HelperTopic(
        id = "quick_exit",
        title = "Leave the app quickly",
        keywords = listOf("quick exit", "exit", "leave", "leave quickly", "leave fast", "escape", "close fast", "close quickly", "hide fast", "panic", "get out", "someone coming", "go back grocery"),
        answer = "Tap the purple X in the middle of the bottom bar on the home screen. It jumps straight back " +
            "to the grocery app. Most screens here have the same X at the bottom.\n\n" +
            "If you haven't set a passcode, leaving also signs you out."
    ),
    HelperTopic(
        id = "disguise",
        title = "How the app stays hidden",
        keywords = listOf("hidden", "disguise", "secret", "grocery", "cover", "get back in", "get in", "open safety", "look like", "looks like"),
        answer = "To anyone else this looks like a grocery and recipe app. To get back into the safety app, tap " +
            "Profile on the grocery app's bottom bar, or Checkout on the Grocery List, then enter your passcode " +
            "or password.",
        buttons = listOf(ask("Leave the app quickly", "quick_exit"))
    ),
    HelperTopic(
        id = "share_location",
        title = "Share my location",
        keywords = listOf("share", "share location", "location", "gps", "track me", "share where", "send location", "turn on location"),
        answer = "Open Safety Net and turn on Share my location. Then tick the contacts who are allowed to see " +
            "where you are - nobody else can.\n\nRight now your location is only shared while the app is open.",
        buttons = listOf(
            open("Open Safety Net", HelperDestination.SAFETY_NET),
            ask("Who can see my location?", "location_privacy")
        )
    ),
    HelperTopic(
        id = "location_privacy",
        title = "Who can see my location?",
        keywords = listOf("who can see", "see my location", "stop sharing", "turn off location", "untick", "hide location", "location private", "who sees"),
        answer = "Only the contacts you tick in Safety Net, and only while sharing is on. Untick someone and they " +
            "stop seeing you straight away. Turning sharing off also removes the last place you shared.",
        buttons = listOf(open("Open Safety Net", HelperDestination.SAFETY_NET))
    ),
    HelperTopic(
        id = "contacts_map",
        title = "See my contacts on a map",
        keywords = listOf("map", "where are my contacts", "find my friend", "contact location", "see contacts", "track contact"),
        answer = "Open Safety Net and tap View map. It shows every contact who is sharing their location with you, " +
            "plus nearby shelters.",
        buttons = listOf(open("Open the map", HelperDestination.SAFETY_MAP))
    ),
    HelperTopic(
        id = "find_shelter",
        title = "Find a shelter",
        keywords = listOf("shelter", "safe place", "place to stay", "somewhere to stay", "sleep", "housing", "leave home", "bed", "women's shelter", "leaving home"),
        answer = "Women's shelters keep their addresses private for safety - call and they'll tell you where to go. " +
            "The Alberta shelter line connects you to the nearest one: 1-866-331-3933.\n\n" +
            "Safety Net also has Find a shelter, which lists Edmonton shelters, and the map shows emergency shelters.",
        buttons = listOf(
            call("Call 1-866-331-3933", ALBERTA_SHELTER_LINE),
            open("Find a shelter", HelperDestination.FIND_SHELTER),
            open("Shelters on the map", HelperDestination.SAFETY_MAP)
        )
    ),
    HelperTopic(
        id = "crisis_lines",
        title = "Crisis lines",
        keywords = listOf("crisis line", "hotline", "phone number", "who can i call", "call someone", "helpline", "resources", "24/7", "number"),
        answer = "24/7 Resources lists crisis lines for every province. In Alberta, the Family Violence Info Line is " +
            "310-1818 - free, any time, in over 170 languages.",
        buttons = listOf(
            open("Open 24/7 Resources", HelperDestination.RESOURCES),
            call("Call 310-1818", ALBERTA_FAMILY_VIOLENCE_LINE)
        )
    ),
    HelperTopic(
        id = "talk_to_someone",
        title = "Talk to someone",
        keywords = listOf("talk to someone", "talk", "counsellor", "counselor", "support worker", "support chat", "someone to talk", "lonely", "chat with someone", "real person", "human"),
        answer = "You can chat privately with a support worker: open Messages and choose the support chat. " +
            "If you'd rather talk on the phone, the Family Violence Info Line (310-1818) is free and open 24/7.",
        buttons = listOf(
            open("Open Messages", HelperDestination.MESSAGES),
            call("Call 310-1818", ALBERTA_FAMILY_VIOLENCE_LINE)
        )
    ),
    HelperTopic(
        id = "messages",
        title = "Message a contact",
        keywords = listOf("message", "text", "send message", "chat", "messages", "write to", "text contact", "message contact"),
        answer = "Open Messages to chat with your trusted contacts. You can only message people you've added as contacts.",
        buttons = listOf(
            open("Open Messages", HelperDestination.MESSAGES),
            ask("Add a trusted contact", "add_contact")
        )
    ),
    HelperTopic(
        id = "add_contact",
        title = "Add a trusted contact",
        keywords = listOf("add contact", "trusted contact", "add friend", "friend request", "contacts", "username", "invite", "accept request"),
        answer = "Tap Contacts on the bottom bar and search for the person's username to send a request. " +
            "Once they accept, you can message them and choose whether they can see your location.",
        buttons = listOf(open("Open Contacts", HelperDestination.TRUSTED_CONTACTS))
    ),
    HelperTopic(
        id = "remove_contact",
        title = "Remove a contact",
        keywords = listOf("remove contact", "delete contact", "block", "unfriend", "remove friend", "decline request", "cancel request"),
        answer = "Open Contacts, tap the person, then Remove contact. They're removed from both sides, can't see " +
            "your location any more, and lose anything you shared with them. You can decline a request with the X next to it.",
        buttons = listOf(open("Open Contacts", HelperDestination.TRUSTED_CONTACTS))
    ),
    HelperTopic(
        id = "documents",
        title = "Keep important documents",
        keywords = listOf("document", "documents", "id", "passport", "photo", "upload", "picture", "birth certificate", "papers", "evidence", "save file"),
        answer = "Open Documents to keep copies of important things - ID, papers, photos - inside the app instead " +
            "of your phone's gallery.",
        buttons = listOf(open("Open Documents", HelperDestination.DOCUMENTS))
    ),
    HelperTopic(
        id = "notes",
        title = "Private notes",
        keywords = listOf("note", "notes", "share", "write down", "journal", "diary", "record", "share note"),
        answer = "Open Notes to write things down privately. You can also share a note with a contact who has a " +
            "Trusted User account.",
        buttons = listOf(open("Open Notes", HelperDestination.NOTES))
    ),
    HelperTopic(
        id = "funds",
        title = "Emergency money",
        keywords = listOf("money", "funds", "gift card", "save money", "emergency fund", "cash", "bank", "card"),
        answer = "Open Funds to keep track of gift cards and other money set aside for an emergency.",
        buttons = listOf(open("Open Funds", HelperDestination.FUNDS))
    ),
    HelperTopic(
        id = "safety_plan",
        title = "Make a safety plan",
        keywords = listOf("safety plan", "plan", "checklist", "prepare", "planning", "what to pack", "get ready"),
        answer = "A safety plan is a list of what you'd do and take if you needed to leave quickly. Safety Planning " +
            "has checklists to help you think it through, and a Find Help button.",
        buttons = listOf(
            open("Open Safety Planning", HelperDestination.SAFETY_PLANNING),
            ask("Find a shelter", "find_shelter")
        )
    ),
    HelperTopic(
        id = "passcode",
        title = "Passcode and signing out",
        keywords = listOf("passcode", "password", "pin", "log out", "logout", "sign out", "forgot password", "lock"),
        answer = "Your passcode keeps the safety app locked behind the grocery app. To sign out, tap the profile " +
            "button at the top right of the home screen and choose Log Out. If you forget your password, use " +
            "Forgot password on the sign-in screen."
    ),
    HelperTopic(
        id = "tutorial",
        title = "App tour",
        keywords = listOf("tutorial", "tour", "how does this app work", "how to use", "guide", "show me around", "learn"),
        answer = "The DEALS tutorial walks you through each part of the app. You can open it any time from the menu " +
            "at the top left of the home screen.",
        buttons = listOf(open("Start the tutorial", HelperDestination.TUTORIAL))
    ),
    HelperTopic(
        id = "thanks",
        title = "Thanks",
        keywords = listOf("thanks", "thank you", "thx", "bye", "goodbye", "ok", "okay", "great"),
        answer = "You're welcome. I'm here whenever you need me - and remember, the X at the bottom takes you out " +
            "of the app fast.",
        buttons = listOf(ask("Something else", "what_can_you_do")),
        smallTalk = true
    )
)

const val GREETING_TOPIC_ID = "what_can_you_do"

/** Shown when nothing matches well enough. */
const val FALLBACK_ANSWER = "Sorry, I'm not sure I understood. Try one of these, or ask in a different way."
