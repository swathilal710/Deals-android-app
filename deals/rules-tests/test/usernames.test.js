// usernames/{lowercase username} -> { uid }: makes usernames unique and lets contacts find each other.
// Emails are never stored here (or on profiles) - username login and password reset look them up on
// the server instead (see login.functions.test.js).
// Writes copy AuthRepository.saveUserProfile; reads copy registerUser / findUserByUsername.
import { describe, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { collection, deleteDoc, deleteField, doc, getDoc, getDocs, limit, query, setDoc, updateDoc, where, writeBatch } from 'firebase/firestore';
import { firestoreAs, firestoreSignedOut, seed, useRulesTestEnvironment } from './helpers.js';

useRulesTestEnvironment();

const ALICE = 'aliceUid';
const ALICE_EMAIL = 'alice@example.com';
const EVE = 'eveUid';

const usernameDoc = (db, name = 'alice') => doc(db, 'usernames', name);
const userDoc = (db, uid) => doc(db, 'users', uid);

/** AuthRepository.saveUserProfile: the profile and the username claim in one batch. */
function register(db, uid, username, { claimUid = uid, profileUsername = username, profileExtra = {}, claimExtra = {} } = {}) {
  const batch = writeBatch(db);
  batch.set(userDoc(db, uid), {
    uid, username: profileUsername, username_lowercase: profileUsername.toLowerCase(), role: 'USER', ...profileExtra,
  });
  batch.set(usernameDoc(db, username.toLowerCase()), { uid: claimUid, ...claimExtra });
  return batch.commit();
}

async function seedAlice() {
  await seed(async (db) => {
    await setDoc(userDoc(db, ALICE), { uid: ALICE, username: 'Alice', username_lowercase: 'alice', role: 'USER' });
    await setDoc(usernameDoc(db), { uid: ALICE });
  });
}

/** An account made by an older app version, which saved the email in both places. */
async function seedLegacyAlice() {
  await seed(async (db) => {
    await setDoc(userDoc(db, ALICE), {
      uid: ALICE, email: ALICE_EMAIL, username: 'Alice', username_lowercase: 'alice', role: 'USER',
    });
    await setDoc(usernameDoc(db), { uid: ALICE, email: ALICE_EMAIL });
  });
}

// ==================================================================== looking a name up

describe('usernames: looking up one name', () => {
  test('anyone can look up a single username (e.g. checking a name is free while signing up)', async () => {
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
    await seedLegacyAlice();
    const db = firestoreSignedOut();
    await assertFails(getDocs(query(collection(db, 'usernames'), where('email', '==', ALICE_EMAIL))));
    await assertFails(getDocs(query(collection(db, 'usernames'), limit(1))));
  });
});

// ==================================================================== claiming a name

describe('usernames: claiming a name when you register', () => {
  test('a new user can claim a free username', async () => {
    await assertSucceeds(register(firestoreAs(ALICE), ALICE, 'Alice'));
  });

  test("a name someone already has can't be claimed", async () => {
    await seedAlice();
    await assertFails(register(firestoreAs(EVE), EVE, 'alice'));
  });

  test('you can only claim a name for your own account', async () => {
    await assertFails(register(firestoreAs(EVE), EVE, 'alice', { claimUid: ALICE }));
  });

  test('the name must match the one on your profile', async () => {
    await assertFails(register(firestoreAs(EVE), EVE, 'alice', { profileUsername: 'eve' }));
  });

  test('usernames are stored in lowercase so "Alice" and "alice" are the same name', async () => {
    const db = firestoreAs(EVE);
    const batch = writeBatch(db);
    batch.set(userDoc(db, EVE), { uid: EVE, username: 'Alice', username_lowercase: 'Alice', role: 'USER' });
    batch.set(usernameDoc(db, 'Alice'), { uid: EVE });
    await assertFails(batch.commit());
  });

  test('only the account id is stored with a username', async () => {
    await assertFails(register(firestoreAs(ALICE), ALICE, 'alice', { claimExtra: { role: 'ADMIN' } }));
  });

  test('someone who is not signed in cannot claim a name', async () => {
    await assertFails(setDoc(usernameDoc(firestoreSignedOut()), { uid: ALICE }));
  });
});

describe('usernames: emails are never stored where others can read them', () => {
  test('a username record cannot hold an email', async () => {
    await assertFails(register(firestoreAs(ALICE), ALICE, 'alice', { claimExtra: { email: ALICE_EMAIL } }));
  });

  test('a new profile cannot hold an email either (any signed-in user can read profiles)', async () => {
    await assertFails(register(firestoreAs(ALICE), ALICE, 'alice', { profileExtra: { email: ALICE_EMAIL } }));
  });

  test('an older account can remove the email it saved, from both places', async () => {
    await seedLegacyAlice();
    // AuthRepository.removeStoredEmail
    const db = firestoreAs(ALICE);
    const batch = writeBatch(db);
    batch.update(userDoc(db, ALICE), { email: deleteField() });
    batch.set(usernameDoc(db), { uid: ALICE });
    await assertSucceeds(batch.commit());
  });

  test("nobody else can touch an older account's records, even to remove the email", async () => {
    await seedLegacyAlice();
    await assertFails(setDoc(usernameDoc(firestoreAs(EVE)), { uid: ALICE }));
    await assertFails(updateDoc(userDoc(firestoreAs(EVE), ALICE), { email: deleteField() }));
  });

  test('removing the email cannot be used to repoint the name', async () => {
    await seedLegacyAlice();
    await assertFails(setDoc(usernameDoc(firestoreAs(ALICE)), { uid: EVE }));
  });
});

// ==================================================================== taking a name over

describe("usernames: nobody can take over someone else's name", () => {
  test("you can't point someone's username at your own account", async () => {
    await seedAlice();
    const eve = firestoreAs(EVE);
    await assertFails(setDoc(usernameDoc(eve), { uid: EVE }));
    await assertFails(updateDoc(usernameDoc(eve), { uid: EVE }));
  });

  test("you can't delete someone's username (so you could claim it next)", async () => {
    await seedAlice();
    await assertFails(deleteDoc(usernameDoc(firestoreAs(EVE))));
  });

  test("even the owner can't add an email back or other data to their name", async () => {
    await seedAlice();
    await assertFails(updateDoc(usernameDoc(firestoreAs(ALICE)), { email: ALICE_EMAIL }));
  });

  test('the owner can release their own name', async () => {
    await seedAlice();
    await assertSucceeds(deleteDoc(usernameDoc(firestoreAs(ALICE))));
  });
});

// ==================================================================== failed-login counters

describe('login_attempts (the server-side failed-login counters)', () => {
  const attemptsDoc = (db, name = 'alice') => doc(db, 'login_attempts', name);

  test("nobody can read them - that would show which names are being attacked", async () => {
    await seed((db) => setDoc(attemptsDoc(db), { failures: 3, windowStartMs: 1, lockedUntilMs: 0 }));
    await assertFails(getDoc(attemptsDoc(firestoreAs(ALICE))));
    await assertFails(getDoc(attemptsDoc(firestoreSignedOut())));
    await assertFails(getDocs(collection(firestoreAs(EVE), 'login_attempts')));
  });

  test("nobody can reset or delete a lockout, not even the account's owner", async () => {
    await seed((db) => setDoc(attemptsDoc(db), { failures: 5, windowStartMs: 1, lockedUntilMs: 9e15 }));
    await assertFails(setDoc(attemptsDoc(firestoreAs(EVE)), { failures: 0, windowStartMs: 0, lockedUntilMs: 0 }));
    await assertFails(deleteDoc(attemptsDoc(firestoreAs(ALICE))));
  });
});
