// Sharing notes and files with Trusted Users: shared_notes, shared_files (Firestore) and
// shared/ + users/{uid}/uploads/ (Storage).
import { describe, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { deleteDoc, doc, getDoc, serverTimestamp, setDoc, updateDoc } from 'firebase/firestore';
import { deleteObject, getMetadata, ref, updateMetadata, uploadBytes } from 'firebase/storage';
import { firestoreAs, seed, seedFriend, seedFriends, seedUser, storageAs, useRulesTestEnvironment } from './helpers.js';

useRulesTestEnvironment();

const OWNER = 'owner';
const TRUSTED = 'trusted';        // a friend with the TRUSTED_USER role - the only valid recipient
const PLAIN_FRIEND = 'friend';    // a friend with the normal USER role
const STRANGER = 'stranger';      // a TRUSTED_USER account the owner isn't friends with

async function seedPeople() {
  await seedUser(OWNER, 'USER');
  await seedUser(TRUSTED, 'TRUSTED_USER');
  await seedUser(PLAIN_FRIEND, 'USER');
  await seedUser(STRANGER, 'TRUSTED_USER');
  await seedFriends(OWNER, TRUSTED);
  await seedFriends(OWNER, PLAIN_FRIEND);
}

// ==================================================================== shared_notes

const note = (recipientId, overrides = {}) => ({
  ownerId: OWNER,
  recipientId,
  noteId: 'note1',
  title: 'Tuesday night',
  content: 'Writing this down in case I need it later.',
  createdAt: serverTimestamp(),
  ...overrides,
});

const noteDoc = (db, recipientId, noteId = 'note1') => doc(db, 'shared_notes', `${noteId}_${recipientId}`);

async function seedSharedNote() {
  await seed((db) => setDoc(noteDoc(db, TRUSTED), { ...note(TRUSTED), createdAt: new Date() }));
}

describe('shared_notes: who a note can be shared with', () => {
  test('a friend with the TRUSTED_USER role', async () => {
    await seedPeople();
    await assertSucceeds(setDoc(noteDoc(firestoreAs(OWNER), TRUSTED), note(TRUSTED)));
  });

  test('not a friend with the normal USER role', async () => {
    await seedPeople();
    await assertFails(setDoc(noteDoc(firestoreAs(OWNER), PLAIN_FRIEND), note(PLAIN_FRIEND)));
  });

  test('not a TRUSTED_USER the owner is not friends with', async () => {
    await seedPeople();
    await assertFails(setDoc(noteDoc(firestoreAs(OWNER), STRANGER), note(STRANGER)));
  });

  test('not a TRUSTED_USER who only has the owner on their side (one-way friendship)', async () => {
    await seedPeople();
    await seedFriend(STRANGER, OWNER);
    await assertFails(setDoc(noteDoc(firestoreAs(OWNER), STRANGER), note(STRANGER)));
  });

  test('not yourself', async () => {
    await seedPeople();
    await assertFails(setDoc(noteDoc(firestoreAs(OWNER), OWNER), note(OWNER)));
  });

  test("nobody can share a note pretending to be its owner", async () => {
    await seedPeople();
    await seedFriends(STRANGER, TRUSTED);
    await assertFails(setDoc(noteDoc(firestoreAs(STRANGER), TRUSTED), note(TRUSTED)));
  });
});

describe('shared_notes: what a share must look like', () => {
  test('the document id must be {noteId}_{recipientId}', async () => {
    await seedPeople();
    await assertFails(setDoc(doc(firestoreAs(OWNER), 'shared_notes', 'anything'), note(TRUSTED)));
    await assertFails(setDoc(noteDoc(firestoreAs(OWNER), TRUSTED, 'otherNote'), note(TRUSTED)));
  });

  test('createdAt must be the server time', async () => {
    await seedPeople();
    await assertFails(setDoc(noteDoc(firestoreAs(OWNER), TRUSTED), note(TRUSTED, { createdAt: new Date() })));
  });

  test('extra fields are rejected', async () => {
    await seedPeople();
    await assertFails(setDoc(noteDoc(firestoreAs(OWNER), TRUSTED), note(TRUSTED, { recipientRole: 'ADMIN' })));
  });

  test('size limits: title up to 200 characters, content up to 20,000', async () => {
    await seedPeople();
    const db = firestoreAs(OWNER);
    await assertFails(setDoc(noteDoc(db, TRUSTED), note(TRUSTED, { title: 'x'.repeat(201) })));
    await assertFails(setDoc(noteDoc(db, TRUSTED), note(TRUSTED, { content: 'x'.repeat(20_001) })));
    await assertSucceeds(setDoc(noteDoc(db, TRUSTED), note(TRUSTED, { content: 'x'.repeat(20_000) })));
  });
});

describe('shared_notes: reading, changing and unsharing', () => {
  test('the owner and the recipient can read it', async () => {
    await seedSharedNote();
    await assertSucceeds(getDoc(noteDoc(firestoreAs(OWNER), TRUSTED)));
    await assertSucceeds(getDoc(noteDoc(firestoreAs(TRUSTED), TRUSTED)));
  });

  test('nobody else can, even another friend of the owner', async () => {
    await seedSharedNote();
    await seedFriends(OWNER, PLAIN_FRIEND);
    await assertFails(getDoc(noteDoc(firestoreAs(PLAIN_FRIEND), TRUSTED)));
    await assertFails(getDoc(noteDoc(firestoreAs(STRANGER), TRUSTED)));
  });

  test('a share can never be edited in place, by anyone', async () => {
    await seedSharedNote();
    await assertFails(updateDoc(noteDoc(firestoreAs(OWNER), TRUSTED), { content: 'changed' }));
    await assertFails(updateDoc(noteDoc(firestoreAs(TRUSTED), TRUSTED), { content: 'changed' }));
  });

  test('only the owner can unshare (delete); the recipient cannot', async () => {
    await seedSharedNote();
    await assertFails(deleteDoc(noteDoc(firestoreAs(TRUSTED), TRUSTED)));
    await assertSucceeds(deleteDoc(noteDoc(firestoreAs(OWNER), TRUSTED)));
  });
});

// ==================================================================== shared_files

const SHARE_ID = `file1_${TRUSTED}`;

const fileRecord = (recipientId, overrides = {}) => ({
  ownerId: OWNER,
  recipientId,
  fileId: 'file1',
  name: 'Lease.pdf',
  category: 'DOCUMENT',
  documentType: 'PDF',
  formattedSize: '220 KB',
  storagePath: `shared/${OWNER}/${recipientId}/file1_${recipientId}/Lease.pdf`,
  createdAt: serverTimestamp(),
  ...overrides,
});

const fileDoc = (db, recipientId) => doc(db, 'shared_files', `file1_${recipientId}`);

describe('shared_files: sharing a document or photo', () => {
  test('can be shared with a TRUSTED_USER friend', async () => {
    await seedPeople();
    await assertSucceeds(setDoc(fileDoc(firestoreAs(OWNER), TRUSTED), fileRecord(TRUSTED)));
  });

  test('cannot be shared with a normal friend or a stranger', async () => {
    await seedPeople();
    await assertFails(setDoc(fileDoc(firestoreAs(OWNER), PLAIN_FRIEND), fileRecord(PLAIN_FRIEND)));
    await assertFails(setDoc(fileDoc(firestoreAs(OWNER), STRANGER), fileRecord(STRANGER)));
  });

  test("the file must be in this share's own private folder", async () => {
    await seedPeople();
    const db = firestoreAs(OWNER);
    const pathOf = (storagePath) => fileRecord(TRUSTED, { storagePath });
    // someone else's backup, another share's folder, and an attempt to climb out of the folder
    await assertFails(setDoc(fileDoc(db, TRUSTED), pathOf(`users/${TRUSTED}/uploads/x/secret.pdf`)));
    await assertFails(setDoc(fileDoc(db, TRUSTED), pathOf(`shared/${OWNER}/${TRUSTED}/otherShare/Lease.pdf`)));
    await assertFails(setDoc(fileDoc(db, TRUSTED), pathOf(`shared/${OWNER}/${TRUSTED}/${SHARE_ID}/../../x.pdf`)));
  });

  test('only PHOTO, DOCUMENT or VIDEO', async () => {
    await seedPeople();
    await assertFails(setDoc(fileDoc(firestoreAs(OWNER), TRUSTED), fileRecord(TRUSTED, { category: 'APP' })));
  });

  test('only the owner and the recipient can see the record, and only the owner can remove it', async () => {
    await seed((db) => setDoc(fileDoc(db, TRUSTED), { ...fileRecord(TRUSTED), createdAt: new Date() }));
    await assertSucceeds(getDoc(fileDoc(firestoreAs(OWNER), TRUSTED)));
    await assertSucceeds(getDoc(fileDoc(firestoreAs(TRUSTED), TRUSTED)));
    await assertFails(getDoc(fileDoc(firestoreAs(STRANGER), TRUSTED)));
    await assertFails(updateDoc(fileDoc(firestoreAs(OWNER), TRUSTED), { name: 'renamed.pdf' }));
    await assertFails(deleteDoc(fileDoc(firestoreAs(TRUSTED), TRUSTED)));
    await assertSucceeds(deleteDoc(fileDoc(firestoreAs(OWNER), TRUSTED)));
  });
});

// ==================================================================== Storage

const MB = 1024 * 1024;
const bytes = (size = 16) => new Uint8Array(size);
const pdf = { contentType: 'application/pdf' };
const sharedPath = `shared/${OWNER}/${TRUSTED}/${SHARE_ID}/Lease.pdf`;

async function seedSharedFile() {
  await seed((_, storage) => uploadBytes(ref(storage, sharedPath), bytes(), pdf));
}

describe('Storage: shared/ (the copy a Trusted User receives)', () => {
  test('the owner can upload a copy into a share folder', async () => {
    await assertSucceeds(uploadBytes(ref(storageAs(OWNER), sharedPath), bytes(), pdf));
  });

  test('nobody can upload into a folder that claims someone else as the owner', async () => {
    await assertFails(uploadBytes(ref(storageAs(TRUSTED), sharedPath), bytes(), pdf));
    await assertFails(uploadBytes(ref(storageAs(STRANGER), sharedPath), bytes(), pdf));
  });

  test('you cannot share a file with yourself', async () => {
    await assertFails(uploadBytes(ref(storageAs(OWNER), `shared/${OWNER}/${OWNER}/s/Lease.pdf`), bytes(), pdf));
  });

  test('files over 15 MB are rejected', async () => {
    await assertFails(uploadBytes(ref(storageAs(OWNER), sharedPath), bytes(15 * MB + 1), pdf));
  });

  test('the owner and the recipient can open it; nobody else can', async () => {
    await seedSharedFile();
    await assertSucceeds(getMetadata(ref(storageAs(OWNER), sharedPath)));
    await assertSucceeds(getMetadata(ref(storageAs(TRUSTED), sharedPath)));
    await assertFails(getMetadata(ref(storageAs(STRANGER), sharedPath)));
  });

  // In Storage, uploading over a file counts as "create" - "update" only means changing metadata
  test('only the owner can replace the contents of a shared copy', async () => {
    await seedSharedFile();
    await assertFails(uploadBytes(ref(storageAs(TRUSTED), sharedPath), bytes(32), pdf));
    await assertFails(uploadBytes(ref(storageAs(STRANGER), sharedPath), bytes(32), pdf));
    await assertSucceeds(uploadBytes(ref(storageAs(OWNER), sharedPath), bytes(32), pdf));
  });

  test("nobody can change a shared copy's metadata, not even the owner", async () => {
    await seedSharedFile();
    await assertFails(updateMetadata(ref(storageAs(OWNER), sharedPath), { contentType: 'text/html' }));
    await assertFails(updateMetadata(ref(storageAs(TRUSTED), sharedPath), { contentType: 'text/html' }));
  });

  test('only the owner can delete a shared copy', async () => {
    await seedSharedFile();
    await assertFails(deleteObject(ref(storageAs(TRUSTED), sharedPath)));
    await assertFails(deleteObject(ref(storageAs(STRANGER), sharedPath)));
    await assertSucceeds(deleteObject(ref(storageAs(OWNER), sharedPath)));
  });
});

describe('Storage: users/{uid}/uploads/ (private cloud backup)', () => {
  const backupPath = (uid) => `users/${uid}/uploads/file1/Lease.pdf`;

  test('only the owner can back up, open and delete their files', async () => {
    await assertSucceeds(uploadBytes(ref(storageAs(OWNER), backupPath(OWNER)), bytes(), pdf));
    await assertSucceeds(getMetadata(ref(storageAs(OWNER), backupPath(OWNER))));

    await assertFails(getMetadata(ref(storageAs(TRUSTED), backupPath(OWNER))));
    await assertFails(uploadBytes(ref(storageAs(TRUSTED), backupPath(OWNER)), bytes(), pdf));
    await assertFails(deleteObject(ref(storageAs(TRUSTED), backupPath(OWNER))));

    await assertSucceeds(deleteObject(ref(storageAs(OWNER), backupPath(OWNER))));
  });

  test('backups over 25 MB are rejected', async () => {
    await assertFails(uploadBytes(ref(storageAs(OWNER), backupPath(OWNER)), bytes(25 * MB + 1), pdf));
  });

  test('the old public uploads/ folder is closed to everyone', async () => {
    await assertFails(uploadBytes(ref(storageAs(OWNER), 'uploads/Lease.pdf'), bytes(), pdf));
  });
});
