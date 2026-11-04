package com.scampy_hippos.deals.data.helper

import com.scampy_hippos.deals.data.SecureEntrance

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
const val CHILD_ABUSE_LINE = "1-800-387-5437"
const val SUICIDE_CRISIS_LINE = "988"
const val SENIORS_SAFE_HOUSE = "780-702-1520"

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
            ask("Add a trusted contact", "add_contact"),
            ask("More topics", "more_topics")
        ),
        smallTalk = true
    ),
    HelperTopic(
        id = "more_topics",
        title = "More topics",
        keywords = listOf("more", "more topics", "all topics", "list", "everything", "other questions"),
        answer = "Here's more I can help with:",
        buttons = listOf(
            ask("What to take if I leave", "what_to_take"),
            ask("Help for my children", "children"),
            ask("Tell contacts I'm safe", "safe_to_stay"),
            ask("Will notifications give me away?", "notifications"),
            ask("Is my phone being watched?", "phone_safety"),
            ask("Protection orders", "protection_order"),
            ask("Who can see my things?", "privacy"),
            ask("Share a file", "share_files"),
            ask("Help in my language", "language"),
            ask("I'm not in Alberta", "other_province")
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
        answer = "To anyone else this looks like a grocery and recipe app. To get back into the safety app, search " +
            "for ${SecureEntrance.CODE} in the grocery app, then tap the ${SecureEntrance.CODE} in \"No recipes found\" " +
            "and enter your passcode or password.",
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
        keywords = listOf("talk to someone", "talk", "speak to someone", "counsellor", "counselor", "support worker", "support chat", "someone to talk", "lonely", "chat with someone", "real person", "human"),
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
        keywords = listOf("message", "text", "send message", "chat", "messages", "write to contact", "text contact", "message contact"),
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
        keywords = listOf("safety plan", "plan", "checklist", "prepare", "planning", "get ready"),
        answer = "A safety plan is a list of what you'd do and take if you needed to leave quickly. Safety Planning " +
            "has checklists to help you think it through, and a Find Help button.",
        buttons = listOf(
            open("Open Safety Planning", HelperDestination.SAFETY_PLANNING),
            ask("What to take if I leave", "what_to_take"),
            ask("Find a shelter", "find_shelter")
        )
    ),
    HelperTopic(
        id = "what_to_take",
        title = "What to take if I leave",
        keywords = listOf("what to take", "what to pack", "pack", "bring", "if leave", "take if leave", "take with me", "go bag", "bag ready", "essentials"),
        answer = "If you can, gather these somewhere you can grab them fast:\n" +
            "- ID: driver's licence, health card, SIN, passport, birth certificates (yours and your children's)\n" +
            "- Bank cards, some cash and any gift cards\n" +
            "- Medications and prescriptions\n" +
            "- Keys, phone and charger\n" +
            "- Important papers: lease, immigration papers, court orders\n" +
            "- Something comforting for each child\n\n" +
            "Keep photos of your documents in Documents, and your gift cards in Funds, in case you have to leave without them.",
        buttons = listOf(
            open("Open Documents", HelperDestination.DOCUMENTS),
            open("Open Funds", HelperDestination.FUNDS)
        )
    ),
    HelperTopic(
        id = "children",
        title = "Help for my children",
        keywords = listOf("kids", "children", "child", "my son", "my daughter", "baby", "custody", "kids with me"),
        answer = "Many women's shelters take children too - the Alberta shelter line (1-866-331-3933) can find one " +
            "near you.\n\nIf a child is being hurt or is at risk, Alberta's Child Abuse Helpline is open 24/7: " +
            "1-800-387-5437.",
        buttons = listOf(
            call("Call a shelter", ALBERTA_SHELTER_LINE),
            call("Call 1-800-387-5437", CHILD_ABUSE_LINE)
        )
    ),
    HelperTopic(
        id = "seniors",
        title = "Help for older adults",
        keywords = listOf("senior", "elder", "elderly", "older adult", "grandparent", "elder abuse", "older person"),
        answer = "SAGE Seniors Safe House in Edmonton helps older adults leaving abuse: 780-702-1520. " +
            "The Family Violence Info Line (310-1818) can also help, 24/7.",
        buttons = listOf(
            call("Call 780-702-1520", SENIORS_SAFE_HOUSE),
            call("Call 310-1818", ALBERTA_FAMILY_VIOLENCE_LINE)
        )
    ),
    HelperTopic(
        id = "men",
        title = "Help for men",
        keywords = listOf("men", "mens", "male", "men's shelter", "for men", "man shelter"),
        answer = "Help is for everyone. The Family Violence Info Line (310-1818) supports anyone, 24/7. " +
            "In Edmonton, the Bruce Reith and Herb Jamieson centres (Hope Mission) take men - they're on the map.",
        buttons = listOf(
            call("Call 310-1818", ALBERTA_FAMILY_VIOLENCE_LINE),
            open("Shelters on the map", HelperDestination.SAFETY_MAP)
        )
    ),
    HelperTopic(
        id = "protection_order",
        title = "Protection orders",
        keywords = listOf("protection order", "restraining order", "emergency protection", "court order", "legal", "lawyer", "police", "keep him away", "keep them away"),
        answer = "In Alberta, an Emergency Protection Order is a court order that can keep an abuser away from you " +
            "and your home. Police can help you apply at any time of day. To talk through your options first, " +
            "call the Family Violence Info Line: 310-1818.\n\nIf you're in danger right now, call 911.",
        buttons = listOf(
            call("Call 310-1818", ALBERTA_FAMILY_VIOLENCE_LINE),
            call("Call 911", EMERGENCY_NUMBER)
        )
    ),
    HelperTopic(
        id = "safe_to_stay",
        title = "Tell contacts I'm safe",
        keywords = listOf("safe to stay", "im safe", "i am safe", "let them know", "status", "check in", "tell contacts", "am i safe"),
        answer = "On the Contacts screen, set Safe to stay to Yes or No. Your trusted contacts see it when they " +
            "open your contact info, so they know how you're doing without a message. You can see theirs the same way.",
        buttons = listOf(open("Open Contacts", HelperDestination.TRUSTED_CONTACTS))
    ),
    HelperTopic(
        id = "notifications",
        title = "Will notifications give me away?",
        keywords = listOf("notification", "notifications", "lock screen", "alert", "pop up", "will they see", "give me away"),
        answer = "No - notifications are disguised as the grocery app, like \"You have a new recipe suggestion\". " +
            "They never show who messaged you or what they said.",
        buttons = listOf(ask("How the app stays hidden", "disguise"))
    ),
    HelperTopic(
        id = "phone_safety",
        title = "Is my phone being watched?",
        keywords = listOf("watched", "watching", "spying", "monitor", "monitoring", "check my phone", "tracking my phone", "hacked", "spyware", "reads my messages"),
        answer = "If you think someone is watching your phone:\n" +
            "- Look for apps you don't recognise\n" +
            "- Check whether your location is shared in other apps, like Google Maps or Find My Device\n" +
            "- Change important passwords, ideally from a device they can't reach\n\n" +
            "In this app, notifications are disguised and the X at the bottom exits fast. If it's not safe to use " +
            "your phone, call 310-1818 from a phone you trust.",
        buttons = listOf(
            ask("Leave the app quickly", "quick_exit"),
            call("Call 310-1818", ALBERTA_FAMILY_VIOLENCE_LINE)
        )
    ),
    HelperTopic(
        id = "privacy",
        title = "Who can see my things?",
        keywords = listOf("private", "privacy", "see my things", "who can see my stuff", "who can read", "is it safe", "see my notes", "see my documents", "my data"),
        answer = "Only you, unless you choose to share:\n" +
            "- Notes and Documents stay private unless you share them with a Trusted User\n" +
            "- Your location is only seen by contacts you tick in Safety Net\n" +
            "- Messages are only between you and that contact\n" +
            "- This helper chat isn't saved - it's wiped when you close it",
        buttons = listOf(ask("Who can see my location?", "location_privacy"))
    ),
    HelperTopic(
        id = "share_files",
        title = "Share a file",
        keywords = listOf("share file", "share document", "share photo", "send document", "send file", "send photo", "trusted user"),
        answer = "You can share documents, photos and notes with a contact who has a Trusted User account - " +
            "for example a family member or support worker. Open Documents or Notes and choose share. " +
            "If you remove a contact, they lose access to everything you shared.",
        buttons = listOf(
            open("Open Documents", HelperDestination.DOCUMENTS),
            open("Open Notes", HelperDestination.NOTES)
        )
    ),
    HelperTopic(
        id = "message_status",
        title = "Did my message send?",
        keywords = listOf("message send", "did message send", "didnt send", "not sent", "unsent", "says sending", "waiting for connection", "offline", "no internet", "no signal"),
        answer = "While a message is on its way it shows \"Sending...\". With no internet it shows \"Waiting for " +
            "connection\" and sends by itself once you're back online. If you log out with unsent messages, " +
            "the app warns you first.",
        buttons = listOf(open("Open Messages", HelperDestination.MESSAGES))
    ),
    HelperTopic(
        id = "language",
        title = "Help in my language",
        keywords = listOf("language", "languages", "translate", "translator", "interpreter", "english", "french", "speak"),
        answer = "Alberta's Family Violence Info Line (310-1818) offers help in over 170 languages, 24/7.",
        buttons = listOf(call("Call 310-1818", ALBERTA_FAMILY_VIOLENCE_LINE))
    ),
    HelperTopic(
        id = "other_province",
        title = "I'm not in Alberta",
        keywords = listOf("not in alberta", "another province", "other province", "ontario", "british columbia", "bc", "saskatchewan", "manitoba", "quebec", "nova scotia", "outside alberta", "canada"),
        answer = "The numbers in this chat are for Alberta. 24/7 Resources lists crisis lines for every province " +
            "and territory.",
        buttons = listOf(open("Open 24/7 Resources", HelperDestination.RESOURCES))
    ),
    HelperTopic(
        id = "mental_health",
        title = "Mental health support",
        keywords = listOf("suicide", "suicidal", "end my life", "kill myself", "depressed", "depression", "anxiety", "anxious", "mental health", "panic attack", "cant cope", "overwhelmed"),
        answer = "You don't have to go through this alone. If you're thinking about suicide or are in crisis, " +
            "call or text 9-8-8, any time - it's free across Canada.",
        buttons = listOf(
            call("Call 988", SUICIDE_CRISIS_LINE),
            ask("Talk to someone", "talk_to_someone")
        )
    ),
    HelperTopic(
        id = "about",
        title = "What is this app?",
        keywords = listOf("deals", "about deals", "who made", "purpose"),
        answer = "DEALS is a safety app hidden inside a grocery app. It helps you stay connected with people you " +
            "trust, share your location safely, keep important things private, and find help when you need it.",
        buttons = listOf(
            ask("How the app stays hidden", "disguise"),
            open("Start the tutorial", HelperDestination.TUTORIAL)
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
