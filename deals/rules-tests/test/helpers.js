// Shared setup for the rules tests. The emulators are started by `npm test`
// (firebase emulators:exec), which also tells this library where to find them.
import { readFileSync } from 'node:fs';
import { after, before, beforeEach } from 'node:test';
import { initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { doc, setDoc, setLogLevel } from 'firebase/firestore';

// The tests make lots of writes the rules are meant to block - don't log each one as an error
setLogLevel('silent');

let testEnv;

/**
 * Call once at the top of a test file. Loads the real rules from the repo, and wipes all
 * data before every test so each one starts from nothing.
 */
export function useRulesTestEnvironment() {
  before(async () => {
    testEnv = await initializeTestEnvironment({
      // "demo-" projects never talk to a real Firebase project
      projectId: 'demo-deals-rules',
      firestore: { rules: readFileSync(new URL('../../firestore.rules', import.meta.url), 'utf8') },
      storage: { rules: readFileSync(new URL('../../storage.rules', import.meta.url), 'utf8') },
    });
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
    await testEnv.clearStorage();
  });

  after(async () => {
    await testEnv?.cleanup();
  });
}

/** Firestore as seen by a signed-in user, with the rules enforced. */
export const firestoreAs = (uid) => testEnv.authenticatedContext(uid).firestore();

/** Firestore as seen by a signed-in user whose account has [email] (Firebase stores it in lowercase). */
export const firestoreAsWithEmail = (uid, email) =>
  testEnv.authenticatedContext(uid, { email: email.toLowerCase() }).firestore();

/** Firestore as seen by someone who isn't signed in. */
export const firestoreSignedOut = () => testEnv.unauthenticatedContext().firestore();

/** Storage as seen by a signed-in user, with the rules enforced. */
export const storageAs = (uid) => testEnv.authenticatedContext(uid).storage();

/** Writes test data directly, skipping the rules (sets up the situation a test needs). */
export async function seed(writes) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await writes(context.firestore(), context.storage());
  });
}

/** A user profile with the given role. */
export const seedUser = (uid, role = 'USER') =>
  seed((db) => setDoc(doc(db, 'users', uid), { username: uid, role }));

/** [friendId] is in [ownerId]'s friends list (one direction only). */
export const seedFriend = (ownerId, friendId) =>
  seed((db) => setDoc(doc(db, 'users', ownerId, 'friends', friendId), { status: 'active' }));

/** Both people have each other in their friends lists, like an accepted request. */
export async function seedFriends(a, b) {
  await seedFriend(a, b);
  await seedFriend(b, a);
}
