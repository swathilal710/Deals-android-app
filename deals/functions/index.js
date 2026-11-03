// Push notifications for new messages. Runs on Firebase, not on the phone, so it can use
// the server credentials needed to send through Firebase Cloud Messaging (FCM).
//
// Pushes are data-only and carry NO message content or sender details: the app always shows
// grocery cover wording (see MyFirebaseMessagingService.COVER_TEXT), so there's nothing to send.

const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineString } = require("firebase-functions/params");
const { setGlobalOptions, logger } = require("firebase-functions/v2");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { FieldValue, getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

const DATABASE = "scampiehipposdeals";
const ANONYMOUS_SENDER_ID = "ANONYMOUS";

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

    await sendToUser(recipientId, {
      type: "chat_message",
      chatRoomId: event.params.roomId,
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
  if (tokensSnap.empty) {
    logger.info("No devices registered, nothing sent", { uid, type: data.type });
    return;
  }

  // FCM data values must all be strings. recipientId lets the app drop pushes meant for
  // a different account (e.g. a stale token left behind by an offline logout).
  const payload = { ...data, recipientId: uid };
  for (const key of Object.keys(payload)) payload[key] = String(payload[key]);

  const response = await getMessaging().sendEachForMulticast({
    tokens: tokensSnap.docs.map((doc) => doc.id),
    data: payload,
    android: { priority: "high" },
  });

  logger.info("Push sent", {
    uid,
    type: data.type,
    devices: tokensSnap.size,
    delivered: response.successCount,
    failed: response.failureCount,
  });

  const staleTokens = [];
  response.responses.forEach((result, i) => {
    const code = result.error?.code;
    if (
      code === "messaging/registration-token-not-registered" ||
      code === "messaging/invalid-registration-token"
    ) {
      logger.info("Removing dead device token", { uid, code });
      staleTokens.push(tokensSnap.docs[i].ref.delete());
    } else if (result.error) {
      logger.warn("Push failed", { uid, code });
    }
  });
  await Promise.all(staleTokens);
}

// ================================================================================================
// Username login and password reset
//
// usernames/{name} only maps a username to an account id - the email stays inside Firebase Auth.
// These run on the server so the email is looked up and used here and never sent to a phone.
// ================================================================================================

// The app's Firebase API key (the same one in google-services.json - it isn't a secret).
// Set in functions/.env.<project id>. Used to check passwords and send reset emails through Auth.
const AUTH_API_KEY = defineString("AUTH_API_KEY", {
  description: "Firebase Web/Android API key used to verify passwords and send reset emails",
});

// Same message for an unknown username and a wrong password, so nobody can test which names exist
const LOGIN_FAILED = "Incorrect username or password.";

/** Calls Firebase Auth's REST API (or the Auth emulator while testing). */
async function callAuthApi(method, body) {
  const emulator = process.env.FIREBASE_AUTH_EMULATOR_HOST;
  const base = emulator
    ? `http://${emulator}/identitytoolkit.googleapis.com`
    : "https://identitytoolkit.googleapis.com";
  const response = await fetch(`${base}/v1/accounts:${method}?key=${AUTH_API_KEY.value()}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  const json = await response.json().catch(() => ({}));
  return { ok: response.ok, json };
}

/** The username as stored (lowercase, trimmed), or null if it can't be one. */
function normalizeUsername(rawUsername) {
  const username = String(rawUsername ?? "").trim().toLowerCase();
  return username && username.length <= 100 && !username.includes("/") ? username : null;
}

/** The account behind a (normalized) username, or null. */
async function accountForUsername(username) {
  if (!username) return null;

  const uid = (await db.doc(`usernames/${username}`).get()).get("uid");
  if (!uid) return null;

  try {
    const user = await getAuth().getUser(uid);
    return user.email ? { uid, email: user.email, username } : null;
  } catch {
    return null; // the Auth account was deleted
  }
}

// ------------------------------------------------------------------ failed-login limit
// 5 wrong passwords for a username within 15 minutes locks username login for that name for
// 15 minutes. Unknown usernames are counted the same way, so a lockout reveals nothing about which
// names exist. Email login isn't affected (Firebase Auth limits that itself), so someone spamming
// wrong passwords can't keep the real owner out. Counters live in login_attempts/{username}, which
// the app can't read or write (see firestore.rules).

const MAX_FAILED_LOGINS = 5;
const FAILED_LOGIN_WINDOW_MS = 15 * 60 * 1000;
const LOGIN_LOCKOUT_MS = 15 * 60 * 1000;

const attemptsDoc = (username) => db.doc(`login_attempts/${username}`);

/** When username login for [username] unlocks, in ms, or 0 if it isn't locked. */
async function lockedUntil(username) {
  const until = (await attemptsDoc(username).get()).get("lockedUntilMs") ?? 0;
  return until > Date.now() ? until : 0;
}

function lockedOutMessage(until) {
  const minutes = Math.max(1, Math.ceil((until - Date.now()) / 60000));
  return `Too many attempts. Try again in ${minutes} minute${minutes === 1 ? "" : "s"}, or log in with your email.`;
}

/** Counts a failed attempt, starting a lockout on the 5th within the window. Returns the lockout end or 0. */
async function recordFailedLogin(username) {
  return db.runTransaction(async (tx) => {
    const ref = attemptsDoc(username);
    const snap = await tx.get(ref);
    const now = Date.now();

    const windowStartMs = snap.get("windowStartMs") ?? 0;
    const inWindow = snap.exists && now - windowStartMs < FAILED_LOGIN_WINDOW_MS;
    const failures = (inWindow ? snap.get("failures") ?? 0 : 0) + 1;
    const lockedUntilMs = failures >= MAX_FAILED_LOGINS ? now + LOGIN_LOCKOUT_MS : 0;

    tx.set(ref, { failures, windowStartMs: inWindow ? windowStartMs : now, lockedUntilMs });
    return lockedUntilMs;
  });
}

/** A failed attempt: counted, then the same answer as always - or the lockout message on the 5th. */
async function failLogin(username) {
  const until = await recordFailedLogin(username);
  if (until) throw new HttpsError("resource-exhausted", lockedOutMessage(until));
  throw new HttpsError("unauthenticated", LOGIN_FAILED);
}

/** Removes emails saved in Firestore by older app versions - Auth already has them. */
async function removeStoredEmail(uid, username) {
  await Promise.all([
    db.doc(`users/${uid}`).update({ email: FieldValue.delete() }).catch(() => {}),
    db.doc(`usernames/${username}`).update({ email: FieldValue.delete() }).catch(() => {}),
  ]);
}

/**
 * { username, password } -> { token }, a one-time token the app signs in with
 * (signInWithCustomToken). Wrong usernames and wrong passwords get the same answer.
 */
exports.signInWithUsername = onCall(async (request) => {
  const password = request.data?.password;
  if (typeof password !== "string" || password.length === 0) {
    throw new HttpsError("invalid-argument", LOGIN_FAILED);
  }

  const username = normalizeUsername(request.data?.username);
  if (!username) throw new HttpsError("unauthenticated", LOGIN_FAILED);

  // While locked, don't check anything - not even a correct password
  const until = await lockedUntil(username);
  if (until) throw new HttpsError("resource-exhausted", lockedOutMessage(until));

  const account = await accountForUsername(username);
  if (!account) return failLogin(username);

  const check = await callAuthApi("signInWithPassword", {
    email: account.email,
    password,
    returnSecureToken: false,
  });
  if (!check.ok || check.json.localId !== account.uid) {
    const reason = String(check.json?.error?.message ?? "");
    if (reason.startsWith("TOO_MANY_ATTEMPTS")) {
      throw new HttpsError("resource-exhausted", "Too many attempts. Please wait a few minutes and try again.");
    }
    if (reason.startsWith("USER_DISABLED")) {
      throw new HttpsError("permission-denied", "This account has been disabled.");
    }
    // A wrong password counts towards the limit. Anything else (e.g. a restricted API key) is a
    // setup problem that would otherwise look like a wrong password - log it, and don't count it.
    if (/^(INVALID_PASSWORD|INVALID_LOGIN_CREDENTIALS|EMAIL_NOT_FOUND)/.test(reason)) {
      return failLogin(username);
    }
    logger.error("Password check failed for a reason other than a wrong password", { reason });
    throw new HttpsError("unauthenticated", LOGIN_FAILED);
  }

  await attemptsDoc(username).delete(); // a successful login clears the count
  await removeStoredEmail(account.uid, account.username);
  return { token: await getAuth().createCustomToken(account.uid) };
});

/**
 * { username } -> { sent: true }. Emails the account's owner Firebase's usual reset link.
 * Always gives the same answer, so it can't be used to find out which usernames exist.
 */
exports.sendPasswordResetForUsername = onCall(async (request) => {
  const account = await accountForUsername(normalizeUsername(request.data?.username));
  if (account) {
    const result = await callAuthApi("sendOobCode", { requestType: "PASSWORD_RESET", email: account.email });
    if (!result.ok) logger.warn("Password reset email failed", { reason: result.json?.error?.message });
  }
  return { sent: true };
});
