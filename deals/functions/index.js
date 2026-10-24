// Push notifications for new messages. Runs on Firebase, not on the phone, so it can use
// the server credentials needed to send through Firebase Cloud Messaging (FCM).
//
// Pushes are data-only: the app decides what the notification actually says
// (see MyFirebaseMessagingService.buildNotificationText), so cover wording lives in the app.

const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { setGlobalOptions, logger } = require("firebase-functions/v2");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

const DATABASE = "scampiehipposdeals";
const ANONYMOUS_SENDER_ID = "ANONYMOUS";
const MAX_TEXT_LENGTH = 500; // FCM payloads are capped at 4KB

// Triggers must run in the same region as the database
setGlobalOptions({ region: "us-west1" });

initializeApp();
const db = getFirestore(DATABASE);

/**
 * Direct chats: chat_rooms/{uidA_uidB}/messages/{messageId}
 * Notifies whichever participant didn't send the message.
 */
exports.notifyChatMessage = onDocumentCreated(
  { document: "chat_rooms/{roomId}/messages/{messageId}", database: DATABASE },
  async (event) => {
    const message = event.data?.data();
    if (!message) return;

    const [userA, userB] = event.params.roomId.split("_");
    const senderId = message.senderId;
    if (senderId !== userA && senderId !== userB) return;
    const recipientId = senderId === userA ? userB : userA;

    const sender = await db.doc(`users/${senderId}`).get();

    await sendToUser(recipientId, {
      type: "chat_message",
      chatRoomId: event.params.roomId,
      senderName: sender.get("username") ?? "",
      text: message.text ?? "",
    });
  }
);

/**
 * Anonymous support: support_conversations/{convId}/messages/{messageId}
 * Requester messages notify the assigned staff member; staff replies notify the requester.
 * The requester's identity is only ever resolved here on the server, never on staff phones.
 */
exports.notifySupportMessage = onDocumentCreated(
  { document: "support_conversations/{convId}/messages/{messageId}", database: DATABASE },
  async (event) => {
    const message = event.data?.data();
    if (!message) return;

    const convId = event.params.convId;
    const conversation = await db.doc(`support_conversations/${convId}`).get();
    if (!conversation.exists) return;

    if (message.senderId === ANONYMOUS_SENDER_ID) {
      const staffId = conversation.get("assignedStaffId");
      if (!staffId) return; // Still in the unassigned queue, nobody to notify yet

      await sendToUser(staffId, {
        type: "support_message",
        conversationId: convId,
        senderName: conversation.get("anonymousAlias") ?? "Anonymous",
        text: message.text ?? "",
      });
    } else {
      // Ownership links live at users/{uid}/support_conversations/{convId}
      const links = await db
        .collectionGroup("support_conversations")
        .where("conversationId", "==", convId)
        .limit(1)
        .get();

      const requesterId = links.docs[0]?.ref.parent.parent?.id;
      if (!requesterId) return;

      await sendToUser(requesterId, {
        type: "support_reply",
        conversationId: convId,
        senderName: "Support",
        text: message.text ?? "",
      });
    }
  }
);

/**
 * Sends a data-only push to every device registered under users/{uid}/fcm_tokens,
 * and removes tokens FCM reports as dead (app uninstalled, token rotated).
 */
async function sendToUser(uid, data) {
  if (!uid) return;

  const tokensSnap = await db.collection(`users/${uid}/fcm_tokens`).get();
  if (tokensSnap.empty) return;

  // FCM data values must all be strings. recipientId lets the app drop pushes meant for
  // a different account (e.g. a stale token left behind by an offline logout).
  const payload = { ...data, recipientId: uid };
  payload.text = String(payload.text).slice(0, MAX_TEXT_LENGTH);
  for (const key of Object.keys(payload)) payload[key] = String(payload[key]);

  const response = await getMessaging().sendEachForMulticast({
    tokens: tokensSnap.docs.map((doc) => doc.id),
    data: payload,
    android: { priority: "high" },
  });

  const staleTokens = [];
  response.responses.forEach((result, i) => {
    const code = result.error?.code;
    if (
      code === "messaging/registration-token-not-registered" ||
      code === "messaging/invalid-registration-token"
    ) {
      staleTokens.push(tokensSnap.docs[i].ref.delete());
    } else if (result.error) {
      logger.warn("Push failed", { uid, code });
    }
  });
  await Promise.all(staleTokens);
}
