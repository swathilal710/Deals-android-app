// users/{uid}/notifications (in-app notification records) and users/{uid}/fcm_tokens (the devices
// push notifications are sent to). Writes copy ChatRepository.sendNotificationRecord and FcmTokenManager.
import { describe, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { addDoc, collection, deleteDoc, doc, getDoc, getDocs, query, serverTimestamp, setDoc, updateDoc, where } from 'firebase/firestore';
import { firestoreAs, firestoreSignedOut, seed, seedFriend, seedFriends, useRulesTestEnvironment } from './helpers.js';

useRulesTestEnvironment();

const ALEX = 'alexUid';      // receives the notification
const SAM = 'samUid';        // Alex's contact, sends a message
const EVE = 'eveUid';        // a stranger

const roomId = (a, b) => (a < b ? `${a}_${b}` : `${b}_${a}`);

// ------------------------------------------------------------------ in-app notifications

const notifications = (db, owner = ALEX) => collection(db, 'users', owner, 'notifications');
const notificationDoc = (db, id = 'n1', owner = ALEX) => doc(db, 'users', owner, 'notifications', id);

/** ChatRepository.sendNotificationRecord */
const notification = (senderId, overrides = {}) => ({
  title: 'New deals are waiting for you',
  body: 'You have a new message',
  chatRoomId: roomId(senderId, ALEX),
  senderId,
  type: 'chat_message',
  timestamp: serverTimestamp(),
  read: false,
  ...overrides,
});

async function seedNotification() {
  await seedFriends(ALEX, SAM);
  await seed((db) => setDoc(notificationDoc(db), { ...notification(SAM), timestamp: new Date() }));
}

describe('notifications: reading and dismissing your own', () => {
  test('you can see your own notifications, including just the unread ones', async () => {
    await seedNotification();
    const db = firestoreAs(ALEX);
    await assertSucceeds(getDocs(notifications(db)));
    await assertSucceeds(getDocs(query(notifications(db), where('read', '==', false))));
  });

  test("nobody else can see them - not the sender, not a stranger, not someone signed out", async () => {
    await seedNotification();
    await assertFails(getDoc(notificationDoc(firestoreAs(SAM))));
    await assertFails(getDocs(notifications(firestoreAs(EVE))));
    await assertFails(getDocs(notifications(firestoreSignedOut())));
  });

  test('you can mark one as read', async () => {
    await seedNotification();
    await assertSucceeds(updateDoc(notificationDoc(firestoreAs(ALEX)), { read: true }));
  });

  test('marking as read is the only change allowed - the text and sender stay as sent', async () => {
    await seedNotification();
    const db = firestoreAs(ALEX);
    await assertFails(updateDoc(notificationDoc(db), { body: 'edited' }));
    await assertFails(updateDoc(notificationDoc(db), { senderId: EVE }));
  });

  test('you can delete your own; nobody else can', async () => {
    await seedNotification();
    await assertFails(deleteDoc(notificationDoc(firestoreAs(SAM))));
    await assertFails(updateDoc(notificationDoc(firestoreAs(SAM)), { read: true }));
    await assertSucceeds(deleteDoc(notificationDoc(firestoreAs(ALEX))));
  });
});

describe('notifications: who can send you one', () => {
  test('a contact can notify you about their message', async () => {
    await seedFriends(ALEX, SAM);
    await assertSucceeds(addDoc(notifications(firestoreAs(SAM)), notification(SAM)));
  });

  test("a stranger can't put a notification on your screen", async () => {
    await assertFails(addDoc(notifications(firestoreAs(EVE)), notification(EVE)));
  });

  test("being in the stranger's own contacts isn't enough - you have to have them as a contact", async () => {
    await seedFriend(EVE, ALEX); // one-sided
    await assertFails(addDoc(notifications(firestoreAs(EVE)), notification(EVE)));
  });

  test("nobody can send one that claims to be from someone else", async () => {
    await seedFriends(ALEX, SAM);
    await seedFriends(ALEX, EVE);
    // Eve is a contact too, but signs it as Sam
    await assertFails(addDoc(notifications(firestoreAs(EVE)), notification(SAM)));
  });

  test('it must point at the chat between the two of you', async () => {
    await seedFriends(ALEX, SAM);
    await assertFails(addDoc(notifications(firestoreAs(SAM)), notification(SAM, { chatRoomId: roomId(SAM, EVE) })));
  });

  test('only chat message notifications, arriving unread, with the server time', async () => {
    await seedFriends(ALEX, SAM);
    const db = firestoreAs(SAM);
    await assertFails(addDoc(notifications(db), notification(SAM, { type: 'security_alert' })));
    await assertFails(addDoc(notifications(db), notification(SAM, { read: true })));
    await assertFails(addDoc(notifications(db), notification(SAM, { timestamp: new Date() })));
  });

  test('extra fields and oversized text are rejected', async () => {
    await seedFriends(ALEX, SAM);
    const db = firestoreAs(SAM);
    await assertFails(addDoc(notifications(db), notification(SAM, { link: 'https://example.com' })));
    await assertFails(addDoc(notifications(db), notification(SAM, { title: 'x'.repeat(101) })));
    await assertFails(addDoc(notifications(db), notification(SAM, { body: 'x'.repeat(501) })));
  });

  test("you can't notify yourself", async () => {
    await assertFails(addDoc(notifications(firestoreAs(ALEX), ALEX), notification(ALEX, { chatRoomId: `${ALEX}_${ALEX}` })));
  });

  test('someone who is not signed in cannot send one', async () => {
    await assertFails(addDoc(notifications(firestoreSignedOut()), notification(SAM)));
  });
});

// ------------------------------------------------------------------ push device tokens

const TOKEN = 'device-token-abc123';
const tokenDoc = (db, owner = ALEX, token = TOKEN) => doc(db, 'users', owner, 'fcm_tokens', token);
const tokenData = () => ({ platform: 'android', updatedAt: serverTimestamp() });

describe('push tokens (which devices your notifications go to)', () => {
  test('you can register and remove your own device', async () => {
    const db = firestoreAs(ALEX);
    await assertSucceeds(setDoc(tokenDoc(db), tokenData()));
    await assertSucceeds(getDoc(tokenDoc(db)));
    await assertSucceeds(deleteDoc(tokenDoc(db)));
  });

  test("nobody can register their own phone under your account (it would receive your notifications)", async () => {
    await seedFriends(ALEX, SAM);
    await assertFails(setDoc(tokenDoc(firestoreAs(EVE), ALEX, 'eves-phone'), tokenData()));
    await assertFails(setDoc(tokenDoc(firestoreAs(SAM), ALEX, 'sams-phone'), tokenData()));
  });

  test("nobody else can see your device tokens", async () => {
    await seed((db) => setDoc(tokenDoc(db), { platform: 'android', updatedAt: new Date() }));
    await assertFails(getDoc(tokenDoc(firestoreAs(EVE))));
    await assertFails(getDocs(collection(firestoreAs(EVE), 'users', ALEX, 'fcm_tokens')));
    await assertFails(getDoc(tokenDoc(firestoreSignedOut())));
  });

  test("nobody else can remove your devices (which would silently stop your notifications)", async () => {
    await seed((db) => setDoc(tokenDoc(db), { platform: 'android', updatedAt: new Date() }));
    await assertFails(deleteDoc(tokenDoc(firestoreAs(EVE))));
  });
});
