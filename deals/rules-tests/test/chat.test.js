// chat_rooms/{uidA_uidB}/messages: private one-to-one chats between contacts.
// The room id is the two user ids sorted and joined with "_" (see ChatViewModel.loadConversation).
import { describe, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { collection, deleteDoc, doc, getDoc, getDocs, limit, orderBy, query, setDoc, updateDoc } from 'firebase/firestore';
import { firestoreAs, firestoreSignedOut, seed, seedFriend, seedFriends, useRulesTestEnvironment } from './helpers.js';

useRulesTestEnvironment();

// Real Firebase user ids are letters and digits only, so they never contain "_"
const ALEX = 'alexUid';
const SAM = 'samUid';
const EAVESDROPPER = 'eveUid';

const roomId = (a, b) => (a < b ? `${a}_${b}` : `${b}_${a}`);
const ROOM = roomId(ALEX, SAM);

// The fields MessagePayload writes
const message = (senderId, overrides = {}) => ({
  messageId: 'm1',
  senderId,
  text: 'Are you okay?',
  timestamp: 1_760_000_000_000,
  anonymous: false,
  recipientRole: null,
  ...overrides,
});

const messageDoc = (db, room = ROOM, id = 'm1') => doc(db, 'chat_rooms', room, 'messages', id);
const messages = (db, room = ROOM) => collection(db, 'chat_rooms', room, 'messages');

async function seedConversation() {
  await seedFriends(ALEX, SAM);
  await seed((db) => setDoc(messageDoc(db), message(ALEX)));
}

describe('chat: who can read a conversation', () => {
  test('both people in the conversation can read it', async () => {
    await seedConversation();
    await assertSucceeds(getDoc(messageDoc(firestoreAs(ALEX))));
    await assertSucceeds(getDoc(messageDoc(firestoreAs(SAM))));
  });

  test('both can load the thread and the latest-message preview the app shows', async () => {
    await seedConversation();
    await assertSucceeds(getDocs(query(messages(firestoreAs(SAM)), orderBy('timestamp'))));
    await assertSucceeds(getDocs(query(messages(firestoreAs(ALEX)), orderBy('timestamp', 'desc'), limit(1))));
  });

  test('another signed-in user cannot read it', async () => {
    await seedConversation();
    await assertFails(getDoc(messageDoc(firestoreAs(EAVESDROPPER))));
    await assertFails(getDocs(messages(firestoreAs(EAVESDROPPER))));
  });

  test("being friends with one of them doesn't give access to their chat with someone else", async () => {
    await seedConversation();
    await seedFriends(ALEX, EAVESDROPPER);
    await assertFails(getDocs(messages(firestoreAs(EAVESDROPPER))));
  });

  test('someone who is not signed in cannot read it', async () => {
    await seedConversation();
    await assertFails(getDoc(messageDoc(firestoreSignedOut())));
  });

  test("an id that only contains yours (e.g. as a prefix) isn't your room", async () => {
    const lookalike = `${ALEX}x_${SAM}`;
    await seed((db) => setDoc(messageDoc(db, lookalike), message(SAM)));
    await assertFails(getDoc(messageDoc(firestoreAs(ALEX), lookalike)));
  });
});

describe('chat: sending a message', () => {
  test('you can message a contact', async () => {
    await seedFriends(ALEX, SAM);
    await assertSucceeds(setDoc(messageDoc(firestoreAs(ALEX)), message(ALEX)));
    await assertSucceeds(setDoc(messageDoc(firestoreAs(SAM), ROOM, 'm2'), message(SAM, { messageId: 'm2' })));
  });

  test('a shared location is just a message, so it works the same way', async () => {
    await seedFriends(ALEX, SAM);
    await assertSucceeds(setDoc(messageDoc(firestoreAs(ALEX)), message(ALEX, { text: '[LOCATION_SHARE] (53.5, -113.4)' })));
  });

  test('you cannot send a message as the other person', async () => {
    await seedFriends(ALEX, SAM);
    await assertFails(setDoc(messageDoc(firestoreAs(ALEX)), message(SAM)));
  });

  test("you cannot post into someone else's conversation, even as yourself", async () => {
    await seedFriends(ALEX, SAM);
    await seedFriends(ALEX, EAVESDROPPER);
    await assertFails(setDoc(messageDoc(firestoreAs(EAVESDROPPER)), message(EAVESDROPPER)));
  });

  test('a stranger who knows your id cannot start a chat with you', async () => {
    await assertFails(setDoc(messageDoc(firestoreAs(EAVESDROPPER), roomId(EAVESDROPPER, SAM)), message(EAVESDROPPER)));
  });

  test("adding someone to your own contacts isn't enough - they have to have you as a contact too", async () => {
    await seedFriend(EAVESDROPPER, SAM); // one-sided: Sam never accepted
    await assertFails(setDoc(messageDoc(firestoreAs(EAVESDROPPER), roomId(EAVESDROPPER, SAM)), message(EAVESDROPPER)));
  });

  test('empty messages are rejected', async () => {
    await seedFriends(ALEX, SAM);
    await assertFails(setDoc(messageDoc(firestoreAs(ALEX)), message(ALEX, { text: '' })));
  });

  test('someone who is not signed in cannot send', async () => {
    await seedFriends(ALEX, SAM);
    await assertFails(setDoc(messageDoc(firestoreSignedOut()), message(ALEX)));
  });
});

describe('chat: messages cannot be rewritten', () => {
  test("nobody can edit or delete the other person's messages", async () => {
    await seedConversation();
    await assertFails(updateDoc(messageDoc(firestoreAs(SAM)), { text: 'I never said that' }));
    await assertFails(deleteDoc(messageDoc(firestoreAs(SAM))));
  });

  test('you cannot overwrite an existing message by sending a new one with the same id', async () => {
    await seedConversation();
    await assertFails(setDoc(messageDoc(firestoreAs(SAM)), message(SAM)));
  });

  test('outsiders cannot edit or delete messages', async () => {
    await seedConversation();
    await assertFails(updateDoc(messageDoc(firestoreAs(EAVESDROPPER)), { text: 'changed' }));
    await assertFails(deleteDoc(messageDoc(firestoreAs(EAVESDROPPER))));
  });

  test('the app never edits or deletes sent messages, so the sender cannot either', async () => {
    await seedConversation();
    await assertFails(updateDoc(messageDoc(firestoreAs(ALEX)), { text: 'edited' }));
    await assertFails(deleteDoc(messageDoc(firestoreAs(ALEX))));
  });
});
