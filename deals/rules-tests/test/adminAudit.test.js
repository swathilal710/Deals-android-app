// admin_audit_log: an append-only record of admin actions, readable only by admins.
// Writes copy AdminRepository (promoteToSupport, demoteFromSupport, setStaffUnavailable).
// The admin feature isn't finished - when new admin actions are added, add them here too.
import { describe, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import {
  addDoc, collection, deleteDoc, doc, getDoc, getDocs, limit, orderBy, query, serverTimestamp, setDoc,
  updateDoc, writeBatch,
} from 'firebase/firestore';
import { firestoreAs, firestoreSignedOut, seed, seedUser, useRulesTestEnvironment } from './helpers.js';

useRulesTestEnvironment();

const ADMIN = 'admin';
const OTHER_ADMIN = 'admin2';
const STAFF = 'staff';
const USER = 'user';

const log = (db) => collection(db, 'admin_audit_log');
const entryDoc = (db, id = 'e1') => doc(db, 'admin_audit_log', id);

// AdminRepository.auditData
const entry = (adminId, action, targetUid, overrides = {}) => ({
  adminId,
  action,
  targetUid,
  targetUsername: targetUid,
  detail: '',
  timestamp: serverTimestamp(),
  ...overrides,
});

async function seedPeople() {
  await seedUser(ADMIN, 'ADMIN');
  await seedUser(OTHER_ADMIN, 'ADMIN');
  await seedUser(STAFF, 'SUPPORT');
  await seedUser(USER, 'USER');
}

async function seedEntry() {
  await seedPeople();
  await seed((db) => setDoc(entryDoc(db), { ...entry(ADMIN, 'PROMOTE_TO_SUPPORT', STAFF), timestamp: new Date() }));
}

// ==================================================================== admin actions

describe('audit log: each admin action is recorded with it', () => {
  test('promoting someone to support staff', async () => {
    await seedPeople();
    const db = firestoreAs(ADMIN);
    const batch = writeBatch(db);
    batch.update(doc(db, 'users', USER), { role: 'SUPPORT' });
    batch.set(doc(log(db)), entry(ADMIN, 'PROMOTE_TO_SUPPORT', USER, { detail: 'Was USER' }));
    await assertSucceeds(batch.commit());
  });

  test('demoting a staff member with no open conversations (and taking them out of the pool)', async () => {
    await seedPeople();
    await seed((db) => setDoc(doc(db, 'support_staff', STAFF), { available: true, openConversationCount: 0 }));
    const db = firestoreAs(ADMIN);
    const batch = writeBatch(db);
    batch.update(doc(db, 'users', STAFF), { role: 'USER' });
    batch.update(doc(db, 'support_staff', STAFF), { available: false });
    batch.set(doc(log(db)), entry(ADMIN, 'DEMOTE_FROM_SUPPORT', STAFF));
    await assertSucceeds(batch.commit());
  });

  test('marking a staff member unavailable', async () => {
    await seedPeople();
    await seed((db) => setDoc(doc(db, 'support_staff', STAFF), { available: true, openConversationCount: 3 }));
    const db = firestoreAs(ADMIN);
    const batch = writeBatch(db);
    batch.update(doc(db, 'support_staff', STAFF), { available: false });
    batch.set(doc(log(db)), entry(ADMIN, 'SET_STAFF_UNAVAILABLE', STAFF));
    await assertSucceeds(batch.commit());
  });

  test("if the action itself is refused, nothing is logged either (it's one batch)", async () => {
    await seedPeople();
    await seed((db) => setDoc(doc(db, 'support_staff', STAFF), { available: true, openConversationCount: 2 }));
    const db = firestoreAs(ADMIN);
    const batch = writeBatch(db);
    batch.update(doc(db, 'users', STAFF), { role: 'USER' }); // refused: still has open conversations
    batch.set(entryDoc(db, 'should-not-exist'), entry(ADMIN, 'DEMOTE_FROM_SUPPORT', STAFF));
    await assertFails(batch.commit());
    await assertFails(getDoc(entryDoc(firestoreAs(USER), 'should-not-exist'))); // (users can't read the log anyway)
    const check = await getDoc(entryDoc(firestoreAs(ADMIN), 'should-not-exist'));
    if (check.exists()) throw new Error('a refused action left a log entry behind');
  });
});

// ==================================================================== reading

describe('audit log: who can read it', () => {
  test('admins can read it, newest first, like the dashboard', async () => {
    await seedEntry();
    const db = firestoreAs(OTHER_ADMIN);
    await assertSucceeds(getDocs(query(log(db), orderBy('timestamp', 'desc'), limit(50))));
    await assertSucceeds(getDoc(entryDoc(db)));
  });

  test('support staff cannot - not even entries about themselves', async () => {
    await seedEntry();
    await assertFails(getDocs(log(firestoreAs(STAFF))));
    await assertFails(getDoc(entryDoc(firestoreAs(STAFF))));
  });

  test('regular users and people who are not signed in cannot', async () => {
    await seedEntry();
    await assertFails(getDocs(log(firestoreAs(USER))));
    await assertFails(getDocs(log(firestoreSignedOut())));
  });
});

// ==================================================================== writing

describe('audit log: who can write to it', () => {
  test('non-admins cannot add entries, even ones naming an admin', async () => {
    await seedPeople();
    await assertFails(addDoc(log(firestoreAs(STAFF)), entry(STAFF, 'PROMOTE_TO_SUPPORT', USER)));
    await assertFails(addDoc(log(firestoreAs(USER)), entry(ADMIN, 'PROMOTE_TO_SUPPORT', USER)));
    await assertFails(addDoc(log(firestoreSignedOut()), entry(ADMIN, 'PROMOTE_TO_SUPPORT', USER)));
  });

  test('an admin can only log actions as themselves', async () => {
    await seedPeople();
    await assertFails(addDoc(log(firestoreAs(ADMIN)), entry(OTHER_ADMIN, 'PROMOTE_TO_SUPPORT', USER)));
  });

  test('the time must be the server time, so entries cannot be backdated', async () => {
    await seedPeople();
    const backdated = entry(ADMIN, 'PROMOTE_TO_SUPPORT', USER, { timestamp: new Date('2020-01-01') });
    await assertFails(addDoc(log(firestoreAs(ADMIN)), backdated));
  });

  test('entries hold exactly the expected fields - nothing extra, nothing missing', async () => {
    await seedPeople();
    const db = firestoreAs(ADMIN);
    await assertFails(addDoc(log(db), entry(ADMIN, 'PROMOTE_TO_SUPPORT', USER, { approvedBy: 'nobody' })));
    const { targetUid, ...withoutTarget } = entry(ADMIN, 'PROMOTE_TO_SUPPORT', USER);
    await assertFails(addDoc(log(db), withoutTarget));
  });

  test('every field must be text of a sensible length', async () => {
    await seedPeople();
    const db = firestoreAs(ADMIN);
    await assertFails(addDoc(log(db), entry(ADMIN, '', USER)));
    await assertFails(addDoc(log(db), entry(ADMIN, 'x'.repeat(51), USER)));
    await assertFails(addDoc(log(db), entry(ADMIN, 'PROMOTE_TO_SUPPORT', 42)));
    await assertFails(addDoc(log(db), entry(ADMIN, 'PROMOTE_TO_SUPPORT', USER, { targetUsername: ['a'] })));
    await assertFails(addDoc(log(db), entry(ADMIN, 'PROMOTE_TO_SUPPORT', USER, { detail: 'x'.repeat(501) })));
  });
});

// ==================================================================== append-only

describe('audit log: entries can never be changed or removed', () => {
  test('not by the admin who wrote it', async () => {
    await seedEntry();
    const db = firestoreAs(ADMIN);
    await assertFails(updateDoc(entryDoc(db), { detail: 'never mind' }));
    await assertFails(deleteDoc(entryDoc(db)));
  });

  test('not by another admin', async () => {
    await seedEntry();
    const db = firestoreAs(OTHER_ADMIN);
    await assertFails(updateDoc(entryDoc(db), { action: 'NOTHING_HAPPENED' }));
    await assertFails(deleteDoc(entryDoc(db)));
  });

  test("an existing entry can't be overwritten by writing a new one with the same id", async () => {
    await seedEntry();
    await assertFails(setDoc(entryDoc(firestoreAs(ADMIN)), entry(ADMIN, 'SET_STAFF_UNAVAILABLE', STAFF)));
  });

  test('not by anyone else', async () => {
    await seedEntry();
    await assertFails(updateDoc(entryDoc(firestoreAs(STAFF)), { detail: 'hidden' }));
    await assertFails(deleteDoc(entryDoc(firestoreAs(STAFF))));
  });
});
