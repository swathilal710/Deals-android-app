// active_locations and safety_status: only the owner and people in the owner's friends list.
import { describe, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { deleteDoc, doc, getDoc, serverTimestamp, setDoc } from 'firebase/firestore';
import { firestoreAs, firestoreSignedOut, seed, seedFriend, seedFriends, useRulesTestEnvironment } from './helpers.js';

useRulesTestEnvironment();

const OWNER = 'owner';
const FRIEND = 'friend';
const STRANGER = 'stranger';

const validLocation = (uid, overrides = {}) => ({
  userId: uid,
  latitude: 53.5461,
  longitude: -113.4938,
  accuracy: 12.5,
  timestamp: 1_760_000_000_000,
  updatedAt: serverTimestamp(),
  ...overrides,
});

const locationDoc = (db, uid = OWNER) => doc(db, 'active_locations', uid);

async function seedOwnersLocation() {
  await seed((db) => setDoc(locationDoc(db), { ...validLocation(OWNER), updatedAt: new Date() }));
}

describe('active_locations: who can see a location', () => {
  test('the owner can see their own location', async () => {
    await seedOwnersLocation();
    await assertSucceeds(getDoc(locationDoc(firestoreAs(OWNER))));
  });

  test("someone in the owner's friends list can see it", async () => {
    await seedOwnersLocation();
    await seedFriends(OWNER, FRIEND);
    await assertSucceeds(getDoc(locationDoc(firestoreAs(FRIEND))));
  });

  test('a stranger cannot see it', async () => {
    await seedOwnersLocation();
    await assertFails(getDoc(locationDoc(firestoreAs(STRANGER))));
  });

  test('someone who is not signed in cannot see it', async () => {
    await seedOwnersLocation();
    await assertFails(getDoc(locationDoc(firestoreSignedOut())));
  });

  test('adding the owner to your own friends list is not enough - the owner has to have added you', async () => {
    await seedOwnersLocation();
    await seedFriend(STRANGER, OWNER); // one-sided, e.g. a pending or declined request
    await assertFails(getDoc(locationDoc(firestoreAs(STRANGER))));
  });

  test('once the owner removes a friend, that person loses access', async () => {
    await seedOwnersLocation();
    await seedFriend(FRIEND, OWNER); // the ex-friend still has the owner listed on their side
    await assertFails(getDoc(locationDoc(firestoreAs(FRIEND))));
  });
});

describe('active_locations: who can change a location', () => {
  test('the owner can share a valid location', async () => {
    await assertSucceeds(setDoc(locationDoc(firestoreAs(OWNER)), validLocation(OWNER)));
  });

  test("nobody can write someone else's location, even a friend", async () => {
    await seedFriends(OWNER, FRIEND);
    await assertFails(setDoc(locationDoc(firestoreAs(FRIEND)), validLocation(OWNER)));
    await assertFails(setDoc(locationDoc(firestoreAs(STRANGER)), validLocation(OWNER)));
  });

  test("the document must name its owner (can't plant a location under another id)", async () => {
    await assertFails(setDoc(locationDoc(firestoreAs(OWNER)), validLocation(STRANGER)));
  });

  test('impossible coordinates are rejected', async () => {
    const db = firestoreAs(OWNER);
    await assertFails(setDoc(locationDoc(db), validLocation(OWNER, { latitude: 91 })));
    await assertFails(setDoc(locationDoc(db), validLocation(OWNER, { latitude: -91 })));
    await assertFails(setDoc(locationDoc(db), validLocation(OWNER, { longitude: 181 })));
    await assertFails(setDoc(locationDoc(db), validLocation(OWNER, { latitude: '53.5' })));
  });

  test('a negative accuracy is rejected', async () => {
    await assertFails(setDoc(locationDoc(firestoreAs(OWNER)), validLocation(OWNER, { accuracy: -1 })));
  });

  test('extra fields are rejected', async () => {
    await assertFails(setDoc(locationDoc(firestoreAs(OWNER)), validLocation(OWNER, { note: 'hi' })));
  });

  test('updatedAt must be the server time, not a time the phone makes up', async () => {
    await assertFails(setDoc(locationDoc(firestoreAs(OWNER)), validLocation(OWNER, { updatedAt: new Date() })));
  });

  test('the owner can stop sharing (delete); a friend cannot do it for them', async () => {
    await seedOwnersLocation();
    await seedFriends(OWNER, FRIEND);
    await assertFails(deleteDoc(locationDoc(firestoreAs(FRIEND))));
    await assertSucceeds(deleteDoc(locationDoc(firestoreAs(OWNER))));
  });
});

describe('safety_status ("safe to stay")', () => {
  const statusDoc = (db, uid = OWNER) => doc(db, 'safety_status', uid);
  const validStatus = (overrides = {}) => ({ safeToStay: true, updatedAt: serverTimestamp(), ...overrides });

  async function seedOwnersStatus() {
    await seed((db) => setDoc(statusDoc(db), { safeToStay: false, updatedAt: new Date() }));
  }

  test('the owner and their friends can see it; a stranger cannot', async () => {
    await seedOwnersStatus();
    await seedFriends(OWNER, FRIEND);
    await assertSucceeds(getDoc(statusDoc(firestoreAs(OWNER))));
    await assertSucceeds(getDoc(statusDoc(firestoreAs(FRIEND))));
    await assertFails(getDoc(statusDoc(firestoreAs(STRANGER))));
    await assertFails(getDoc(statusDoc(firestoreSignedOut())));
  });

  test('the owner can set it', async () => {
    await assertSucceeds(setDoc(statusDoc(firestoreAs(OWNER)), validStatus()));
  });

  test("nobody else can set it, even a friend", async () => {
    await seedFriends(OWNER, FRIEND);
    await assertFails(setDoc(statusDoc(firestoreAs(FRIEND)), validStatus()));
  });

  test('it must be a true/false value with the server time and nothing else', async () => {
    const db = firestoreAs(OWNER);
    await assertFails(setDoc(statusDoc(db), validStatus({ safeToStay: 'yes' })));
    await assertFails(setDoc(statusDoc(db), validStatus({ updatedAt: new Date() })));
    await assertFails(setDoc(statusDoc(db), validStatus({ reason: 'hidden' })));
  });

  test('the owner can clear it back to "not set" (delete); a friend cannot', async () => {
    await seedOwnersStatus();
    await seedFriends(OWNER, FRIEND);
    await assertFails(deleteDoc(statusDoc(firestoreAs(FRIEND))));
    await assertSucceeds(deleteDoc(statusDoc(firestoreAs(OWNER))));
  });
});
