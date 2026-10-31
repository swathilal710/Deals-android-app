// usernames/{lowercase username} -> { uid, email }: makes usernames unique, lets people log in or
// reset their password with a username (before signing in), and lets contacts find each other.
// Writes copy AuthRepository.saveUserProfile; reads copy loginUser / registerUser / findUserByUsername.
import { describe, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { collection, deleteDoc, doc, getDoc, getDocs, limit, query, setDoc, updateDoc, where, writeBatch } from 'firebase/firestore';
import { firestoreAs, firestoreAsWithEmail, firestoreSignedOut, seed, useRulesTestEnvironment } from './helpers.js';

useRulesTestEnvironment();

const ALICE = 'aliceUid';
const ALICE_EMAIL = 'alice@example.com';
const EVE = 'eveUid';
const EVE_EMAIL = 'eve@example.com';

const usernameDoc = (db, name = 'alice') => doc(db, 'usernames', name);
const userDoc = (db, uid) => doc(db, 'users', uid);

/** AuthRepository.saveUserProfile: the profile and the username claim in one batch. */
function register(db, uid, email, username, { claimUid = uid, claimEmail = email, profileUsername = username } = {}) {
  const batch = writeBatch(db);
  batch.set(userDoc(db, uid), {
    uid, email, username: profileUsername, username_lowercase: profileUsername.toLowerCase(), role: 'USER',
  });
  batch.set(usernameDoc(db, username.toLowerCase()), { uid: claimUid, email: claimEmail });
  return batch.commit();
}

async function seedAlice() {
  await seed(async (db) => {
    await setDoc(userDoc(db, ALICE), {
      uid: ALICE, email: ALICE_EMAIL, username: 'Alice', username_lowercase: 'alice', role: 'USER',
    });
    await setDoc(usernameDoc(db), { uid: ALICE, email: ALICE_EMAIL });
  });
}

// ==================================================================== looking a name up

describe('usernames: looking up one name', () => {
  test('anyone can look up a single username - needed to log in or reset a password with it', async () => {
    await seedAlice();
    await assertSucceeds(getDoc(usernameDoc(firestoreSignedOut())));
  });

  test('checking whether a name is free works before you have an account', async () => {
    await assertSucceeds(getDoc(usernameDoc(firestoreSignedOut(), 'not_taken_yet')));
  });

  test('signed-in users can look a name up to add a contact', async () => {
    await seedAlice();
    await assertSucceeds(getDoc(usernameDoc(firestoreAs(EVE))));
  });
});

describe('usernames: nobody can download the whole list', () => {
  test('listing every username (and email) is refused, signed in or not', async () => {
    await seedAlice();
    await assertFails(getDocs(collection(firestoreSignedOut(), 'usernames')));
    await assertFails(getDocs(collection(firestoreAs(EVE), 'usernames')));
  });

  test("searching the list by email (to find someone's username) is refused", async () => {
    await seedAlice();
    const db = firestoreSignedOut();
    await assertFails(getDocs(query(collection(db, 'usernames'), where('email', '==', ALICE_EMAIL))));
    await assertFails(getDocs(query(collection(db, 'usernames'), limit(1))));
  });
});

// ==================================================================== claiming a name

describe('usernames: claiming a name when you register', () => {
  test('a new user can claim a free username', async () => {
    await assertSucceeds(register(firestoreAsWithEmail(ALICE, ALICE_EMAIL), ALICE, ALICE_EMAIL, 'Alice'));
  });

  test('your email can differ in capitals from how Firebase stores it', async () => {
    await assertSucceeds(register(firestoreAsWithEmail(ALICE, ALICE_EMAIL), ALICE, 'Alice@Example.com', 'Alice'));
  });

  test("a name someone already has can't be claimed", async () => {
    await seedAlice();
    await assertFails(register(firestoreAsWithEmail(EVE, EVE_EMAIL), EVE, EVE_EMAIL, 'alice'));
  });

  test('you can only claim a name for your own account', async () => {
    await assertFails(register(firestoreAsWithEmail(EVE, EVE_EMAIL), EVE, EVE_EMAIL, 'alice', { claimUid: ALICE }));
  });

  test("you can't attach someone else's email (login by username would go to their account)", async () => {
    await assertFails(register(firestoreAsWithEmail(EVE, EVE_EMAIL), EVE, EVE_EMAIL, 'eve', { claimEmail: ALICE_EMAIL }));
  });

  test('the name must match the one on your profile', async () => {
    await assertFails(register(firestoreAsWithEmail(EVE, EVE_EMAIL), EVE, EVE_EMAIL, 'alice', { profileUsername: 'eve' }));
  });

  test('usernames are stored in lowercase so "Alice" and "alice" are the same name', async () => {
    const db = firestoreAsWithEmail(EVE, EVE_EMAIL);
    const batch = writeBatch(db);
    batch.set(userDoc(db, EVE), { uid: EVE, email: EVE_EMAIL, username: 'Alice', username_lowercase: 'Alice', role: 'USER' });
    batch.set(usernameDoc(db, 'Alice'), { uid: EVE, email: EVE_EMAIL });
    await assertFails(batch.commit());
  });

  test('only uid and email are stored', async () => {
    const db = firestoreAsWithEmail(ALICE, ALICE_EMAIL);
    const batch = writeBatch(db);
    batch.set(userDoc(db, ALICE), { uid: ALICE, email: ALICE_EMAIL, username: 'alice', username_lowercase: 'alice', role: 'USER' });
    batch.set(usernameDoc(db), { uid: ALICE, email: ALICE_EMAIL, role: 'ADMIN' });
    await assertFails(batch.commit());
  });

  test('someone who is not signed in cannot claim a name', async () => {
    await assertFails(setDoc(usernameDoc(firestoreSignedOut()), { uid: ALICE, email: ALICE_EMAIL }));
  });
});

// ==================================================================== taking a name over

describe("usernames: nobody can take over someone else's name", () => {
  test("you can't point someone's username at your own account", async () => {
    await seedAlice();
    const eve = firestoreAsWithEmail(EVE, EVE_EMAIL);
    await assertFails(setDoc(usernameDoc(eve), { uid: EVE, email: EVE_EMAIL }));
    await assertFails(updateDoc(usernameDoc(eve), { uid: EVE }));
  });

  test("you can't delete someone's username (so you could claim it next)", async () => {
    await seedAlice();
    await assertFails(deleteDoc(usernameDoc(firestoreAs(EVE))));
  });

  test("even the owner can't quietly repoint their name to a different email", async () => {
    await seedAlice();
    await assertFails(updateDoc(usernameDoc(firestoreAsWithEmail(ALICE, ALICE_EMAIL)), { email: EVE_EMAIL }));
  });

  test('the owner can release their own name', async () => {
    await seedAlice();
    await assertSucceeds(deleteDoc(usernameDoc(firestoreAs(ALICE))));
  });
});
