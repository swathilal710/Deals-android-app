// Friend requests and friendships: users/{uid}/friend_requests and users/{uid}/friends.
// Being in someone's friends list is what lets you see their live location and safe-to-stay
// status and message them, so nobody may get into a friends list without that person agreeing.
// The writes below copy SocialRepository.
import { describe, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { collection, deleteDoc, doc, getDoc, getDocs, query, serverTimestamp, setDoc, where, writeBatch } from 'firebase/firestore';
import { firestoreAs, firestoreSignedOut, seed, seedFriend, seedFriends, useRulesTestEnvironment } from './helpers.js';

useRulesTestEnvironment();

const SENDER = 'sender';
const RECEIVER = 'receiver';
const EVE = 'eve';          // tries to get into someone's friends list without their agreement
const VICTIM = 'victim';

const requestDoc = (db, owner, other) => doc(db, 'users', owner, 'friend_requests', other);
const friendDoc = (db, owner, friend) => doc(db, 'users', owner, 'friends', friend);

// ------------------------------------------------------------------ app actions

/** SocialRepository.sendFriendRequest */
function sendRequest(db, from, to) {
  const batch = writeBatch(db);
  batch.set(requestDoc(db, from, to), { status: 'sent' });
  batch.set(requestDoc(db, to, from), { status: 'received' });
  return batch.commit();
}

/** SocialRepository.acceptFriendRequest - both sides in one batch */
function acceptBothSides(db, me, them) {
  const batch = writeBatch(db);
  batch.delete(requestDoc(db, me, them));
  batch.set(friendDoc(db, me, them), { status: 'active' });
  batch.set(friendDoc(db, them, me), { status: 'active' });
  batch.delete(requestDoc(db, them, me));
  return batch.commit();
}

/** SocialRepository.acceptWithSignal - the fallback for older rules */
function acceptWithSignal(db, me, them) {
  const batch = writeBatch(db);
  batch.delete(requestDoc(db, me, them));
  batch.set(friendDoc(db, me, them), { status: 'active' });
  batch.set(requestDoc(db, them, me), { status: 'accepted' });
  return batch.commit();
}

const seedPendingRequest = () =>
  seed(async (db) => {
    await setDoc(requestDoc(db, SENDER, RECEIVER), { status: 'sent' });
    await setDoc(requestDoc(db, RECEIVER, SENDER), { status: 'received' });
  });

// ==================================================================== the normal flow

describe('friend requests: the normal flow', () => {
  test('you can send someone a request', async () => {
    await assertSucceeds(sendRequest(firestoreAs(SENDER), SENDER, RECEIVER));
  });

  test('the receiver can accept it, making the friendship two-sided', async () => {
    await seedPendingRequest();
    await assertSucceeds(acceptBothSides(firestoreAs(RECEIVER), RECEIVER, SENDER));
  });

  test('the fallback accept (older app versions) works too', async () => {
    await seedPendingRequest();
    await assertSucceeds(acceptWithSignal(firestoreAs(RECEIVER), RECEIVER, SENDER));
  });

  test("once your request is accepted, your app can add them to your list and tidy up", async () => {
    await seed((db) => setDoc(requestDoc(db, SENDER, RECEIVER), { status: 'accepted' }));
    const db = firestoreAs(SENDER);
    await assertSucceeds(setDoc(friendDoc(db, SENDER, RECEIVER), { status: 'active' }));
    await assertSucceeds(deleteDoc(requestDoc(db, SENDER, RECEIVER)));
  });

  test('either person can withdraw or clear a pending request', async () => {
    await seedPendingRequest();
    await assertSucceeds(deleteDoc(requestDoc(firestoreAs(SENDER), RECEIVER, SENDER)));
    await assertSucceeds(deleteDoc(requestDoc(firestoreAs(RECEIVER), SENDER, RECEIVER)));
  });

  test('you can remove a friend from your own list', async () => {
    await seedFriends(SENDER, RECEIVER);
    await assertSucceeds(deleteDoc(friendDoc(firestoreAs(SENDER), SENDER, RECEIVER)));
  });

  test('you can re-add someone who still has you as a friend', async () => {
    await seedFriend(RECEIVER, SENDER);
    await assertSucceeds(setDoc(friendDoc(firestoreAs(SENDER), SENDER, RECEIVER), { status: 'active' }));
  });
});

// ==================================================================== declining and removing

/** SocialRepository.deleteFriendRequest - decline (receiver) or cancel (sender) */
function deleteRequest(db, me, them) {
  const batch = writeBatch(db);
  batch.delete(requestDoc(db, me, them));
  batch.delete(requestDoc(db, them, me));
  return batch.commit();
}

const viewerDoc = (db, owner, viewer) => doc(db, 'users', owner, 'location_viewers', viewer);

/** SocialRepository.removeFriend - both sides, plus any leftover requests and location access */
function removeFriend(db, me, them) {
  const batch = writeBatch(db);
  batch.delete(friendDoc(db, me, them));
  batch.delete(friendDoc(db, them, me));
  batch.delete(requestDoc(db, me, them));
  batch.delete(requestDoc(db, them, me));
  batch.delete(viewerDoc(db, me, them));
  batch.delete(viewerDoc(db, them, me));
  return batch.commit();
}

describe('friend requests: declining, cancelling and removing', () => {
  test('the receiver can decline a request (both sides are cleared)', async () => {
    await seedPendingRequest();
    await assertSucceeds(deleteRequest(firestoreAs(RECEIVER), RECEIVER, SENDER));
  });

  test('the sender can cancel a request they sent', async () => {
    await seedPendingRequest();
    await assertSucceeds(deleteRequest(firestoreAs(SENDER), SENDER, RECEIVER));
  });

  test("nobody else can clear someone's requests", async () => {
    await seedPendingRequest();
    await assertFails(deleteRequest(firestoreAs(EVE), SENDER, RECEIVER));
    await assertFails(deleteDoc(requestDoc(firestoreAs(EVE), SENDER, RECEIVER)));
  });

  test('either friend can end the friendship on both sides', async () => {
    await seedFriends(SENDER, RECEIVER);
    await assertSucceeds(removeFriend(firestoreAs(RECEIVER), RECEIVER, SENDER));
  });

  test("after removal, neither can see the other's location or message them", async () => {
    await seedFriends(SENDER, RECEIVER);
    await seed(async (db) => {
      await setDoc(doc(db, 'active_locations', SENDER), {
        userId: SENDER, latitude: 53.5, longitude: -113.4, accuracy: 5, timestamp: 1, updatedAt: new Date(),
      });
      await setDoc(viewerDoc(db, SENDER, RECEIVER), { grantedAt: new Date() });
    });
    await assertSucceeds(getDoc(doc(firestoreAs(RECEIVER), 'active_locations', SENDER)));
    await removeFriend(firestoreAs(SENDER), SENDER, RECEIVER);

    const receiver = firestoreAs(RECEIVER);
    await assertFails(getDoc(doc(receiver, 'active_locations', SENDER)));
    const room = SENDER < RECEIVER ? `${SENDER}_${RECEIVER}` : `${RECEIVER}_${SENDER}`;
    await assertFails(setDoc(doc(receiver, 'chat_rooms', room, 'messages', 'm1'), {
      messageId: 'm1', senderId: RECEIVER, text: 'hello?', timestamp: 1,
    }));
  });

  test('removing someone also lets you take back what you shared with them', async () => {
    // SharedNotesRepository.unshareAllWith: find my shares to them, then delete each
    await seed((db) => setDoc(doc(db, 'shared_notes', `note1_${RECEIVER}`), {
      ownerId: SENDER, recipientId: RECEIVER, noteId: 'note1', title: 't', content: 'c', createdAt: new Date(),
    }));
    const db = firestoreAs(SENDER);
    const mine = query(collection(db, 'shared_notes'), where('ownerId', '==', SENDER), where('recipientId', '==', RECEIVER));
    const snapshot = await assertSucceeds(getDocs(mine));
    for (const share of snapshot.docs) await assertSucceeds(deleteDoc(share.ref));
  });

  test("a third person can't end someone else's friendship", async () => {
    await seedFriends(SENDER, RECEIVER);
    await assertFails(removeFriend(firestoreAs(EVE), SENDER, RECEIVER));
  });
});

// ==================================================================== privacy

describe('friend requests: privacy', () => {
  test('only you can see your requests and friends list', async () => {
    await seedPendingRequest();
    await seedFriends(SENDER, VICTIM);
    await assertSucceeds(getDocs(collection(firestoreAs(SENDER), 'users', SENDER, 'friend_requests')));
    await assertSucceeds(getDocs(collection(firestoreAs(SENDER), 'users', SENDER, 'friends')));
    await assertFails(getDocs(collection(firestoreAs(EVE), 'users', SENDER, 'friend_requests')));
    await assertFails(getDocs(collection(firestoreAs(EVE), 'users', SENDER, 'friends')));
    // even the person on the other end can't browse your lists
    await assertFails(getDoc(requestDoc(firestoreAs(RECEIVER), SENDER, RECEIVER)));
    await assertFails(getDoc(friendDoc(firestoreAs(VICTIM), SENDER, VICTIM)));
  });

  test('someone who is not signed in can do nothing', async () => {
    await assertFails(sendRequest(firestoreSignedOut(), SENDER, RECEIVER));
    await assertFails(getDocs(collection(firestoreSignedOut(), 'users', SENDER, 'friends')));
  });
});

// ==================================================================== forcing a friendship

describe("friend requests: nobody can force their way into someone's friends list", () => {
  test("end to end: a stranger can't get into someone's friends list and see their live location", async () => {
    await seed((db) => setDoc(doc(db, 'active_locations', VICTIM), {
      userId: VICTIM, latitude: 53.5, longitude: -113.4, accuracy: 5, timestamp: 1, updatedAt: new Date(),
    }));
    const eve = firestoreAs(EVE);

    // Every route in, tried one after another - each step is allowed to fail
    await setDoc(requestDoc(eve, VICTIM, EVE), { status: 'sent' }).catch(() => {});
    await setDoc(friendDoc(eve, VICTIM, EVE), { status: 'active' }).catch(() => {});
    await setDoc(requestDoc(eve, VICTIM, EVE), { status: 'accepted' }).catch(() => {});

    await assertFails(getDoc(doc(eve, 'active_locations', VICTIM)));
  });

  test("you can't add yourself to someone's friends list directly", async () => {
    await assertFails(setDoc(friendDoc(firestoreAs(EVE), VICTIM, EVE), { status: 'active' }));
  });

  test('you can\'t fake a request "from" them and then accept it yourself', async () => {
    // Eve writes into the victim's request list as though the victim had asked Eve...
    await assertFails(setDoc(requestDoc(firestoreAs(EVE), VICTIM, EVE), { status: 'sent' }));
    // ...and even if that note were there, she can't use it to add herself
    await assertFails(setDoc(friendDoc(firestoreAs(EVE), VICTIM, EVE), { status: 'active' }));
  });

  test('you can\'t mark your own request to them as "accepted" on their behalf', async () => {
    await seed((db) => setDoc(requestDoc(db, VICTIM, EVE), { status: 'received' }));
    // The victim's app would turn an "accepted" note into a friendship automatically
    await assertFails(setDoc(requestDoc(firestoreAs(EVE), EVE, VICTIM), { status: 'accepted' }));
    await assertFails(setDoc(requestDoc(firestoreAs(EVE), VICTIM, EVE), { status: 'accepted' }));
  });

  test("you can't drop a request into someone's list without sending it from your side too", async () => {
    await assertFails(setDoc(requestDoc(firestoreAs(EVE), VICTIM, EVE), { status: 'received' }));
  });

  test("you can't send a request on someone else's behalf", async () => {
    await assertFails(sendRequest(firestoreAs(EVE), VICTIM, RECEIVER));
  });

  test('you can\'t accept a request nobody sent you', async () => {
    await assertFails(acceptBothSides(firestoreAs(EVE), EVE, VICTIM));
    await assertFails(acceptWithSignal(firestoreAs(EVE), EVE, VICTIM));
  });

  test("you can't accept a request that was sent to someone else", async () => {
    await seedPendingRequest(); // sender -> receiver
    await assertFails(setDoc(friendDoc(firestoreAs(EVE), SENDER, EVE), { status: 'active' }));
  });

  test("the person you sent a request to can't make you their friend by rewriting your side", async () => {
    await seedPendingRequest();
    // receiver may accept, but can't, say, flip your outgoing request into an incoming one
    await assertFails(setDoc(requestDoc(firestoreAs(RECEIVER), SENDER, RECEIVER), { status: 'received' }));
  });

  test('you can\'t claim someone sent you a request by editing your own list', async () => {
    // Pretending the victim asked Eve, so Eve could add the victim to her list
    await assertFails(setDoc(requestDoc(firestoreAs(EVE), EVE, VICTIM), { status: 'received' }));
  });

  test("you can't add someone to your own list unless they asked, accepted, or already have you", async () => {
    // Being in YOUR list lets you share notes and files with them, so it needs their agreement too
    await assertFails(setDoc(friendDoc(firestoreAs(EVE), EVE, VICTIM), { status: 'active' }));
  });

  test("you can't remove people from lists you're not part of", async () => {
    await seedFriends(SENDER, RECEIVER);
    await assertFails(deleteDoc(friendDoc(firestoreAs(EVE), SENDER, RECEIVER)));
    await assertFails(deleteDoc(friendDoc(firestoreAs(EVE), RECEIVER, SENDER)));
  });

  test('you can\'t befriend yourself', async () => {
    await assertFails(sendRequest(firestoreAs(EVE), EVE, EVE));
    await assertFails(setDoc(friendDoc(firestoreAs(EVE), EVE, EVE), { status: 'active' }));
  });

  test('request and friend entries hold only the expected status', async () => {
    await seedPendingRequest();
    const db = firestoreAs(RECEIVER);
    const batch = writeBatch(db);
    batch.set(friendDoc(db, RECEIVER, SENDER), { status: 'active', since: serverTimestamp() });
    await assertFails(batch.commit());
    await assertFails(setDoc(requestDoc(firestoreAs(EVE), EVE, VICTIM), { status: 'sent', note: 'hi' }));
  });
});
