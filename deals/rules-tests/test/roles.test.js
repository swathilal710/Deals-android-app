// users/{uid}.role: nobody can give themselves more power, and admins can only move
// accounts between USER, TRUSTED_USER and SUPPORT.
import { describe, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { doc, setDoc, updateDoc } from 'firebase/firestore';
import { firestoreAs, firestoreSignedOut, seed, seedUser, useRulesTestEnvironment } from './helpers.js';

useRulesTestEnvironment();

const userDoc = (db, uid) => doc(db, 'users', uid);

describe('creating an account', () => {
  test('a new account can be a USER or TRUSTED_USER', async () => {
    await assertSucceeds(setDoc(userDoc(firestoreAs('u1'), 'u1'), { username: 'u1', role: 'USER' }));
    await assertSucceeds(setDoc(userDoc(firestoreAs('u2'), 'u2'), { username: 'u2', role: 'TRUSTED_USER' }));
  });

  test('a new account cannot make itself SUPPORT or ADMIN', async () => {
    await assertFails(setDoc(userDoc(firestoreAs('u1'), 'u1'), { username: 'u1', role: 'SUPPORT' }));
    await assertFails(setDoc(userDoc(firestoreAs('u1'), 'u1'), { username: 'u1', role: 'ADMIN' }));
  });

  test('you must be signed in', async () => {
    await assertFails(setDoc(userDoc(firestoreSignedOut(), 'u1'), { username: 'u1', role: 'USER' }));
  });
});

describe('changing your own profile', () => {
  test('you can edit your profile without touching your role', async () => {
    await seedUser('u1', 'USER');
    await assertSucceeds(updateDoc(userDoc(firestoreAs('u1'), 'u1'), { username: 'new_name' }));
  });

  test('you cannot change your own role, up or sideways', async () => {
    await seedUser('u1', 'USER');
    const db = firestoreAs('u1');
    await assertFails(updateDoc(userDoc(db, 'u1'), { role: 'ADMIN' }));
    await assertFails(updateDoc(userDoc(db, 'u1'), { role: 'SUPPORT' }));
    await assertFails(updateDoc(userDoc(db, 'u1'), { role: 'TRUSTED_USER' }));
  });

  test('an admin cannot change their own role either', async () => {
    await seedUser('admin', 'ADMIN');
    await assertFails(updateDoc(userDoc(firestoreAs('admin'), 'admin'), { role: 'SUPPORT' }));
  });

  test("you cannot edit someone else's profile", async () => {
    await seedUser('u1', 'USER');
    await seedUser('u2', 'USER');
    await assertFails(updateDoc(userDoc(firestoreAs('u2'), 'u1'), { username: 'hacked' }));
  });
});

describe("an admin changing someone else's role", () => {
  test('an admin can move an account between USER, TRUSTED_USER and SUPPORT', async () => {
    await seedUser('admin', 'ADMIN');
    await seedUser('u1', 'USER');
    const db = firestoreAs('admin');
    await assertSucceeds(updateDoc(userDoc(db, 'u1'), { role: 'SUPPORT' }));
    await assertSucceeds(updateDoc(userDoc(db, 'u1'), { role: 'TRUSTED_USER' }));
    await assertSucceeds(updateDoc(userDoc(db, 'u1'), { role: 'USER' }));
  });

  test('an admin cannot make anyone else an ADMIN (that is only done in the Firebase console)', async () => {
    await seedUser('admin', 'ADMIN');
    await seedUser('u1', 'USER');
    await assertFails(updateDoc(userDoc(firestoreAs('admin'), 'u1'), { role: 'ADMIN' }));
  });

  test('an admin cannot demote another admin', async () => {
    await seedUser('admin', 'ADMIN');
    await seedUser('admin2', 'ADMIN');
    await assertFails(updateDoc(userDoc(firestoreAs('admin'), 'admin2'), { role: 'USER' }));
  });

  test('an admin can change only the role, nothing else on the profile', async () => {
    await seedUser('admin', 'ADMIN');
    await seedUser('u1', 'USER');
    await assertFails(updateDoc(userDoc(firestoreAs('admin'), 'u1'), { role: 'SUPPORT', username: 'renamed' }));
  });

  test('a support staff member with open conversations cannot be demoted', async () => {
    await seedUser('admin', 'ADMIN');
    await seedUser('staff', 'SUPPORT');
    await seed((db) => setDoc(doc(db, 'support_staff', 'staff'), { available: true, openConversationCount: 2 }));
    await assertFails(updateDoc(userDoc(firestoreAs('admin'), 'staff'), { role: 'USER' }));
  });

  test('a support staff member with no open conversations can be demoted', async () => {
    await seedUser('admin', 'ADMIN');
    await seedUser('staff', 'SUPPORT');
    await seed((db) => setDoc(doc(db, 'support_staff', 'staff'), { available: false, openConversationCount: 0 }));
    await assertSucceeds(updateDoc(userDoc(firestoreAs('admin'), 'staff'), { role: 'USER' }));
  });

  test('non-admins cannot change anyone else\'s role', async () => {
    await seedUser('staff', 'SUPPORT');
    await seedUser('u1', 'USER');
    await assertFails(updateDoc(userDoc(firestoreAs('staff'), 'u1'), { role: 'SUPPORT' }));
  });
});
