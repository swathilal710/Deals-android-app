// active_locations: only the owner, and contacts the owner has ticked in Safety Net
// (users/{owner}/location_viewers). safety_status: the owner and anyone in the owner's friends list.
import { describe, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { collection, deleteDoc, doc, getDoc, getDocs, serverTimestamp, setDoc } from 'firebase/firestore';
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

const viewerDoc = (db, viewer, owner = OWNER) => doc(db, 'users', owner, 'location_viewers', viewer);
const viewers = (db, owner = OWNER) => collection(db, 'users', owner, 'location_viewers');

/** The owner has ticked [viewer] in Safety Net */
const seedViewer = (viewer, owner = OWNER) =>
  seed((db) => setDoc(viewerDoc(db, viewer, owner), { grantedAt: new Date() }));

describe('active_locations: who can see a location', () => {
  test('the owner can see their own location', async () => {
    await seedOwnersLocation();
    await assertSucceeds(getDoc(locationDoc(firestoreAs(OWNER))));
  });

  test('a contact the owner has ticked can see it', async () => {
    await seedOwnersLocation();
    await seedFriends(OWNER, FRIEND);
    await seedViewer(FRIEND);
    await assertSucceeds(getDoc(locationDoc(firestoreAs(FRIEND))));
  });

  test("a contact the owner hasn't ticked cannot see it", async () => {
    await seedOwnersLocation();
    await seedFriends(OWNER, FRIEND);
    await assertFails(getDoc(locationDoc(firestoreAs(FRIEND))));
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

  test('once the owner removes a friend, that person loses access - even if still ticked', async () => {
    await seedOwnersLocation();
    await seedFriend(FRIEND, OWNER); // the ex-friend still has the owner listed on their side
    await seedViewer(FRIEND);        // and the tick was left behind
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

describe('location_viewers: choosing who can see your location', () => {
  const grant = () => ({ grantedAt: serverTimestamp() });

  test('you can tick and untick your own contacts', async () => {
    await seedFriends(OWNER, FRIEND);
    const db = firestoreAs(OWNER);
    await assertSucceeds(setDoc(viewerDoc(db, FRIEND), grant()));
    await assertSucceeds(getDocs(viewers(db)));
    await assertSucceeds(deleteDoc(viewerDoc(db, FRIEND)));
  });

  test("you can only tick people in your contacts", async () => {
    await seedFriend(STRANGER, OWNER); // one-sided
    await assertFails(setDoc(viewerDoc(firestoreAs(OWNER), STRANGER), grant()));
  });

  test('nobody can add themselves to your list, even a contact', async () => {
    await seedFriends(OWNER, FRIEND);
    await assertFails(setDoc(viewerDoc(firestoreAs(FRIEND), FRIEND), grant()));
    await assertFails(setDoc(viewerDoc(firestoreAs(STRANGER), STRANGER), grant()));
  });

  test('only you can see who is on your list', async () => {
    await seedFriends(OWNER, FRIEND);
    await seedViewer(FRIEND);
    await assertFails(getDocs(viewers(firestoreAs(FRIEND))));
    await assertFails(getDoc(viewerDoc(firestoreAs(FRIEND), FRIEND)));
    await assertFails(getDocs(viewers(firestoreSignedOut())));
  });

  test('the entry holds only the server time it was granted', async () => {
    await seedFriends(OWNER, FRIEND);
    const db = firestoreAs(OWNER);
    await assertFails(setDoc(viewerDoc(db, FRIEND), { grantedAt: new Date() }));
    await assertFails(setDoc(viewerDoc(db, FRIEND), { ...grant(), note: 'x' }));
  });

  test('a contact can take themselves off your list (when the friendship ends), but not anyone else', async () => {
    await seedFriends(OWNER, FRIEND);
    await seedViewer(FRIEND);
    await seedViewer(STRANGER);
    await assertFails(deleteDoc(viewerDoc(firestoreAs(FRIEND), STRANGER)));
    await assertSucceeds(deleteDoc(viewerDoc(firestoreAs(FRIEND), FRIEND)));
  });

  test('unticking a contact stops them seeing your location', async () => {
    await seedOwnersLocation();
    await seedFriends(OWNER, FRIEND);
    await seedViewer(FRIEND);
    await assertSucceeds(getDoc(locationDoc(firestoreAs(FRIEND))));
    await deleteDoc(viewerDoc(firestoreAs(OWNER), FRIEND));
    await assertFails(getDoc(locationDoc(firestoreAs(FRIEND))));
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
