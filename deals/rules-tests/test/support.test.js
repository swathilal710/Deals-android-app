// Anonymous support chat: support_conversations, their messages, support_staff, and the private
// ownership links at users/{uid}/support_conversations. The writes below copy SupportChatRepository.
import { describe, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import {
  collection, collectionGroup, deleteDoc, doc, getDoc, getDocs, increment, query, runTransaction,
  setDoc, updateDoc, where, writeBatch,
} from 'firebase/firestore';
import { firestoreAs, firestoreSignedOut, seed, seedUser, useRulesTestEnvironment } from './helpers.js';

useRulesTestEnvironment();

const REQUESTER = 'requester';     // USER asking for help
const OTHER_USER = 'otherUser';    // another USER
const STAFF = 'staff';             // SUPPORT, assigned to the conversation
const OTHER_STAFF = 'otherStaff';  // SUPPORT, not assigned
const ADMIN = 'admin';
const CONV = 'conv1';

const NOW = 1_760_000_000_000;

// ------------------------------------------------------------------ data shapes the app writes

const conversation = (overrides = {}) => ({
  id: CONV,
  anonymousAlias: 'Anonymous #4821',
  assignedStaffId: null,
  status: 'UNASSIGNED',
  createdAt: NOW,
  lastMessage: 'I need help',
  lastTimestamp: NOW,
  ...overrides,
});

const requesterMessage = (id = 'm1', overrides = {}) => ({
  messageId: id,
  senderId: 'ANONYMOUS',
  text: 'I need help',
  timestamp: NOW,
  anonymous: true,
  recipientRole: 'SUPPORT',
  ...overrides,
});

const staffMessage = (staffUid, id = 'r1', overrides = {}) => ({
  messageId: id,
  senderId: staffUid,
  text: "I'm here. Are you safe right now?",
  timestamp: NOW + 1,
  anonymous: false,
  recipientRole: null,
  ...overrides,
});

const convDoc = (db, id = CONV) => doc(db, 'support_conversations', id);
const messageDoc = (db, id = 'm1', conv = CONV) => doc(db, 'support_conversations', conv, 'messages', id);
const messages = (db, conv = CONV) => collection(db, 'support_conversations', conv, 'messages');
const ownerLink = (db, uid = REQUESTER, conv = CONV) => doc(db, 'users', uid, 'support_conversations', conv);
const staffDoc = (db, uid = STAFF) => doc(db, 'support_staff', uid);

// ------------------------------------------------------------------ seeding

async function seedPeople() {
  await seedUser(REQUESTER, 'USER');
  await seedUser(OTHER_USER, 'USER');
  await seedUser(STAFF, 'SUPPORT');
  await seedUser(OTHER_STAFF, 'SUPPORT');
  await seedUser(ADMIN, 'ADMIN');
}

const seedStaffPool = (uid, available, openConversationCount = 0) =>
  seed((db) => setDoc(staffDoc(db, uid), { available, openConversationCount }));

/** An existing conversation owned by REQUESTER, with one message from them. */
async function seedConversation(overrides = {}) {
  await seedPeople();
  await seed(async (db) => {
    await setDoc(convDoc(db), conversation(overrides));
    await setDoc(messageDoc(db), requesterMessage());
    await setDoc(ownerLink(db), { createdAt: NOW, conversationId: CONV });
  });
}

const seedOpenConversation = () => seedConversation({ assignedStaffId: STAFF, status: 'OPEN' });

// ------------------------------------------------------------------ app actions

/** SupportChatRepository.createConversation, without a staff member (goes to the queue). */
function startUnassigned(db, uid = REQUESTER, convOverrides = {}, messageOverrides = {}) {
  const batch = writeBatch(db);
  batch.set(convDoc(db), conversation(convOverrides));
  batch.set(messageDoc(db), requesterMessage('m1', messageOverrides));
  batch.set(ownerLink(db, uid), { createdAt: NOW, conversationId: CONV });
  return batch.commit();
}

/** SupportChatRepository.createConversation, delegated to an available staff member. */
function startAssigned(db, staffUid = STAFF) {
  return runTransaction(db, async (tx) => {
    const staff = await tx.get(staffDoc(db, staffUid));
    if (staff.data()?.available !== true) throw new Error('staff not available');
    tx.set(convDoc(db), conversation({ assignedStaffId: staffUid, status: 'OPEN' }));
    tx.set(messageDoc(db), requesterMessage());
    tx.set(ownerLink(db), { createdAt: NOW, conversationId: CONV });
    tx.update(staffDoc(db, staffUid), { openConversationCount: increment(1) });
  });
}

/** SupportChatRepository.postMessage: the message plus the conversation preview, in one batch. */
function post(db, message) {
  const batch = writeBatch(db);
  batch.set(messageDoc(db, message.messageId), message);
  batch.update(convDoc(db), { lastMessage: message.text, lastTimestamp: message.timestamp });
  return batch.commit();
}

/** SupportChatRepository.claimConversation */
function claim(db, staffUid) {
  return runTransaction(db, async (tx) => {
    await tx.get(convDoc(db));
    tx.update(convDoc(db), { assignedStaffId: staffUid, status: 'OPEN' });
    tx.set(staffDoc(db, staffUid), { openConversationCount: increment(1) }, { merge: true });
  });
}

/** SupportChatRepository.closeConversation */
function close(db, assignedStaffUid = STAFF) {
  return runTransaction(db, async (tx) => {
    await tx.get(convDoc(db));
    tx.update(convDoc(db), { status: 'CLOSED' });
    tx.update(staffDoc(db, assignedStaffUid), { openConversationCount: increment(-1) });
  });
}

/** SupportChatRepository.setStaffAvailability */
const setAvailability = (db, uid, available) =>
  setDoc(staffDoc(db, uid), { available, openConversationCount: increment(0) }, { merge: true });

// ==================================================================== starting a conversation

describe('support: asking for help', () => {
  test('a user can start a conversation that waits in the queue', async () => {
    await seedPeople();
    await assertSucceeds(startUnassigned(firestoreAs(REQUESTER)));
  });

  test('a trusted user can too', async () => {
    await seedPeople();
    await seedUser('trusted', 'TRUSTED_USER');
    await assertSucceeds(startUnassigned(firestoreAs('trusted'), 'trusted'));
  });

  test('it can go straight to an available staff member, whose count goes up by one', async () => {
    await seedPeople();
    await seedStaffPool(STAFF, true, 2);
    await assertSucceeds(startAssigned(firestoreAs(REQUESTER)));
  });

  test('it cannot be handed to a staff member who is unavailable', async () => {
    await seedPeople();
    await seedStaffPool(STAFF, false, 0);
    const db = firestoreAs(REQUESTER);
    const batch = writeBatch(db);
    batch.set(convDoc(db), conversation({ assignedStaffId: STAFF, status: 'OPEN' }));
    batch.set(messageDoc(db), requesterMessage());
    batch.set(ownerLink(db), { createdAt: NOW, conversationId: CONV });
    await assertFails(batch.commit());
  });

  test('support staff and admins cannot open requests themselves', async () => {
    await seedPeople();
    await assertFails(startUnassigned(firestoreAs(STAFF), STAFF));
    await assertFails(startUnassigned(firestoreAs(ADMIN), ADMIN));
  });

  test('you must be signed in', async () => {
    await assertFails(startUnassigned(firestoreSignedOut()));
  });
});

describe('support: the requester stays anonymous', () => {
  test("the conversation can't carry anything that identifies the requester", async () => {
    await seedPeople();
    await assertFails(startUnassigned(firestoreAs(REQUESTER), REQUESTER, { requesterId: REQUESTER }));
  });

  test('the requester must post as ANONYMOUS, never with their real id', async () => {
    await seedPeople();
    await assertFails(startUnassigned(firestoreAs(REQUESTER), REQUESTER, {}, { senderId: REQUESTER }));
  });

  test("staff can't read the private links that tie a conversation to a person", async () => {
    await seedConversation();
    await assertFails(getDoc(ownerLink(firestoreAs(STAFF))));
    await assertFails(getDocs(collection(firestoreAs(STAFF), 'users', REQUESTER, 'support_conversations')));
  });

  test("staff can't search every user's links at once to unmask someone", async () => {
    await seedConversation();
    const db = firestoreAs(STAFF);
    await assertFails(getDocs(query(collectionGroup(db, 'support_conversations'), where('conversationId', '==', CONV))));
  });

  test('only the requester can read their own links', async () => {
    await seedConversation();
    await assertSucceeds(getDoc(ownerLink(firestoreAs(REQUESTER))));
    await assertFails(getDoc(ownerLink(firestoreAs(OTHER_USER))));
  });

  test("a conversation can't be started without the requester's private link", async () => {
    await seedPeople();
    const db = firestoreAs(REQUESTER);
    const batch = writeBatch(db);
    batch.set(convDoc(db), conversation());
    batch.set(messageDoc(db), requesterMessage());
    await assertFails(batch.commit());
  });

  test("nobody can attach themselves to someone else's existing conversation", async () => {
    await seedConversation();
    const db = firestoreAs(OTHER_USER);
    await assertFails(setDoc(ownerLink(db, OTHER_USER), { createdAt: NOW, conversationId: CONV }));
    await assertFails(getDoc(convDoc(db)));
  });
});

// ==================================================================== who can see what

describe('support: who can see a conversation', () => {
  test('the requester can see their conversation and its messages', async () => {
    await seedOpenConversation();
    await assertSucceeds(getDoc(convDoc(firestoreAs(REQUESTER))));
    await assertSucceeds(getDocs(messages(firestoreAs(REQUESTER))));
  });

  test('other users cannot', async () => {
    await seedOpenConversation();
    await assertFails(getDoc(convDoc(firestoreAs(OTHER_USER))));
    await assertFails(getDocs(messages(firestoreAs(OTHER_USER))));
  });

  test('the assigned staff member can; other staff cannot', async () => {
    await seedOpenConversation();
    await assertSucceeds(getDoc(convDoc(firestoreAs(STAFF))));
    await assertSucceeds(getDocs(messages(firestoreAs(STAFF))));
    await assertFails(getDoc(convDoc(firestoreAs(OTHER_STAFF))));
    await assertFails(getDocs(messages(firestoreAs(OTHER_STAFF))));
  });

  test('any staff member can see a conversation waiting in the queue', async () => {
    await seedConversation();
    await assertSucceeds(getDoc(convDoc(firestoreAs(OTHER_STAFF))));
    await assertSucceeds(getDocs(messages(firestoreAs(OTHER_STAFF))));
  });

  test("staff can list their own conversations and the queue, but not everyone's", async () => {
    await seedOpenConversation();
    const db = firestoreAs(STAFF);
    const all = collection(db, 'support_conversations');
    await assertSucceeds(getDocs(query(all, where('assignedStaffId', '==', STAFF))));
    await assertSucceeds(getDocs(query(all, where('status', '==', 'UNASSIGNED'))));
    await assertFails(getDocs(all));
    await assertFails(getDocs(query(all, where('assignedStaffId', '==', OTHER_STAFF))));
  });

  test('users and admins cannot list support conversations', async () => {
    await seedOpenConversation();
    await assertFails(getDocs(collection(firestoreAs(REQUESTER), 'support_conversations')));
    await assertFails(getDocs(collection(firestoreAs(ADMIN), 'support_conversations')));
  });
});

// ==================================================================== messaging

describe('support: sending messages', () => {
  test('the requester can send a follow-up (and update the preview)', async () => {
    await seedOpenConversation();
    await assertSucceeds(post(firestoreAs(REQUESTER), requesterMessage('m2', { text: 'Thank you' })));
  });

  test('the assigned staff member can reply as themselves', async () => {
    await seedOpenConversation();
    await assertSucceeds(post(firestoreAs(STAFF), staffMessage(STAFF)));
  });

  test('staff cannot pretend to be the requester', async () => {
    await seedOpenConversation();
    await assertFails(post(firestoreAs(STAFF), requesterMessage('m2')));
  });

  test('other staff cannot reply to a conversation that is not theirs', async () => {
    await seedOpenConversation();
    await assertFails(post(firestoreAs(OTHER_STAFF), staffMessage(OTHER_STAFF)));
  });

  test("staff can't reply to a queued conversation without claiming it first", async () => {
    await seedConversation();
    await assertFails(post(firestoreAs(STAFF), staffMessage(STAFF)));
  });

  test("other users can't post into the conversation", async () => {
    await seedOpenConversation();
    await assertFails(post(firestoreAs(OTHER_USER), requesterMessage('m2')));
  });

  test('nobody can post once it is closed', async () => {
    await seedConversation({ assignedStaffId: STAFF, status: 'CLOSED' });
    await assertFails(post(firestoreAs(REQUESTER), requesterMessage('m2')));
    await assertFails(post(firestoreAs(STAFF), staffMessage(STAFF)));
  });

  test('messages must be 1-2000 characters and stored under their own id', async () => {
    await seedOpenConversation();
    const db = firestoreAs(REQUESTER);
    await assertFails(post(db, requesterMessage('m2', { text: '' })));
    await assertFails(post(db, requesterMessage('m2', { text: 'x'.repeat(2001) })));
    await assertSucceeds(post(db, requesterMessage('m3', { text: 'x'.repeat(2000) })));
    await assertFails(setDoc(messageDoc(db, 'wrongId'), requesterMessage('m4')));
  });

  test('messages can never be edited or deleted', async () => {
    await seedOpenConversation();
    for (const uid of [REQUESTER, STAFF]) {
      await assertFails(updateDoc(messageDoc(firestoreAs(uid)), { text: 'changed' }));
      await assertFails(deleteDoc(messageDoc(firestoreAs(uid))));
    }
  });

  test('the requester can only touch the preview, not the status or assignment', async () => {
    await seedOpenConversation();
    const db = firestoreAs(REQUESTER);
    await assertFails(updateDoc(convDoc(db), { status: 'CLOSED' }));
    await assertFails(updateDoc(convDoc(db), { assignedStaffId: OTHER_STAFF }));
  });
});

// ==================================================================== claiming and closing

describe('support: claiming and closing', () => {
  test('a staff member can claim a conversation from the queue', async () => {
    await seedConversation();
    await seedStaffPool(STAFF, true, 0);
    await assertSucceeds(claim(firestoreAs(STAFF), STAFF));
  });

  test("a conversation someone already claimed can't be claimed again", async () => {
    await seedOpenConversation();
    await seedStaffPool(OTHER_STAFF, true, 0);
    await assertFails(claim(firestoreAs(OTHER_STAFF), OTHER_STAFF));
  });

  test("staff can't claim on someone else's behalf, and users can't claim at all", async () => {
    await seedConversation();
    await seedStaffPool(STAFF, true, 0);
    await seedStaffPool(OTHER_STAFF, true, 0);
    await assertFails(claim(firestoreAs(STAFF), OTHER_STAFF));
    await assertFails(updateDoc(convDoc(firestoreAs(REQUESTER)), { assignedStaffId: REQUESTER, status: 'OPEN' }));
  });

  test('the assigned staff member can close it (freeing up one slot)', async () => {
    await seedOpenConversation();
    await seedStaffPool(STAFF, true, 1);
    await assertSucceeds(close(firestoreAs(STAFF)));
  });

  test("other staff can't close it, and nobody can reopen it", async () => {
    await seedOpenConversation();
    await seedStaffPool(STAFF, true, 1);
    await assertFails(updateDoc(convDoc(firestoreAs(OTHER_STAFF)), { status: 'CLOSED' }));

    await seed((db) => updateDoc(convDoc(db), { status: 'CLOSED' }));
    await assertFails(updateDoc(convDoc(firestoreAs(STAFF)), { status: 'OPEN' }));
  });

  test('conversations can never be deleted', async () => {
    await seedOpenConversation();
    await assertFails(deleteDoc(convDoc(firestoreAs(REQUESTER))));
    await assertFails(deleteDoc(convDoc(firestoreAs(STAFF))));
    await assertFails(deleteDoc(convDoc(firestoreAs(ADMIN))));
  });
});

// ==================================================================== the staff pool

describe('support: the staff availability pool', () => {
  test('a staff member can join the pool and change their availability', async () => {
    await seedPeople();
    await assertSucceeds(setAvailability(firestoreAs(STAFF), STAFF, true));
    await assertSucceeds(setAvailability(firestoreAs(STAFF), STAFF, false));
  });

  test("users can't add themselves (or anyone) to the pool", async () => {
    await seedPeople();
    await assertFails(setAvailability(firestoreAs(REQUESTER), REQUESTER, true));
    await assertFails(setAvailability(firestoreAs(REQUESTER), STAFF, true));
  });

  test("staff can't change another staff member's entry", async () => {
    await seedPeople();
    await seedStaffPool(OTHER_STAFF, true, 3);
    await assertFails(setAvailability(firestoreAs(STAFF), OTHER_STAFF, false));
  });

  test('a requester can only bump an available staff member\'s count by exactly one', async () => {
    await seedPeople();
    await seedStaffPool(STAFF, true, 2);
    await seedStaffPool(OTHER_STAFF, false, 0);
    const db = firestoreAs(REQUESTER);
    await assertFails(updateDoc(staffDoc(db, STAFF), { openConversationCount: 4 }));
    await assertFails(updateDoc(staffDoc(db, STAFF), { openConversationCount: 0 }));
    await assertFails(updateDoc(staffDoc(db, STAFF), { available: false }));
    await assertFails(updateDoc(staffDoc(db, OTHER_STAFF), { openConversationCount: 1 }));
  });

  test("staff can't rewrite their own count (it's what decides whether they can be demoted)", async () => {
    await seedPeople();
    await seedStaffPool(STAFF, true, 3);
    const db = firestoreAs(STAFF);
    await assertFails(updateDoc(staffDoc(db), { openConversationCount: 0 }));
    await assertFails(updateDoc(staffDoc(db), { openConversationCount: -5 }));
    await assertFails(updateDoc(staffDoc(db), { openConversationCount: 'zero' }));
  });

  test("staff's count moves one step at a time and never goes below zero", async () => {
    await seedPeople();
    await seedStaffPool(STAFF, true, 1);
    const db = firestoreAs(STAFF);
    await assertSucceeds(updateDoc(staffDoc(db), { openConversationCount: increment(-1) }));
    await assertFails(updateDoc(staffDoc(db), { openConversationCount: increment(-1) }));
    await assertSucceeds(updateDoc(staffDoc(db), { openConversationCount: increment(1) }));
  });

  test('an admin can take a staff member out of the pool, but not put them in', async () => {
    await seedPeople();
    await seedStaffPool(STAFF, true, 1);
    await assertSucceeds(updateDoc(staffDoc(firestoreAs(ADMIN)), { available: false }));
    await assertFails(updateDoc(staffDoc(firestoreAs(ADMIN)), { available: true }));
    await assertFails(updateDoc(staffDoc(firestoreAs(ADMIN)), { openConversationCount: 0 }));
  });

  test('nobody can remove an entry from the pool', async () => {
    await seedPeople();
    await seedStaffPool(STAFF, false, 0);
    await assertFails(deleteDoc(staffDoc(firestoreAs(STAFF))));
    await assertFails(deleteDoc(staffDoc(firestoreAs(ADMIN))));
  });
});
