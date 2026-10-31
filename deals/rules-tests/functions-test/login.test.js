// signInWithUsername and sendPasswordResetForUsername (functions/index.js), run for real on the
// local Auth, Firestore and Functions emulators. Run with: npm run test:functions
//
// The point of these functions: someone can log in or reset their password with a username,
// and the account's email is used on the server only - it never reaches the phone.
import assert from 'node:assert/strict';
import { beforeEach, describe, test } from 'node:test';

const PROJECT = 'demo-deals-rules';
const DATABASE = 'scampiehipposdeals';
const AUTH = `http://${process.env.FIREBASE_AUTH_EMULATOR_HOST}`;
const FIRESTORE = `http://${process.env.FIRESTORE_EMULATOR_HOST}`;
const FUNCTIONS = 'http://127.0.0.1:5001';

const EMAIL = 'alice@example.com';
const PASSWORD = 'correct horse battery';

// ------------------------------------------------------------------ emulator helpers

async function json(response) {
  const text = await response.text();
  return text ? JSON.parse(text) : {};
}

/** Calls a callable function the way the Android app does. */
async function call(name, data) {
  const response = await fetch(`${FUNCTIONS}/${PROJECT}/us-west1/${name}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ data }),
  });
  return json(response);
}

async function createAccount(email = EMAIL, password = PASSWORD) {
  const response = await fetch(`${AUTH}/identitytoolkit.googleapis.com/v1/accounts:signUp?key=test`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password, returnSecureToken: true }),
  });
  return (await json(response)).localId;
}

const docUrl = (path) => `${FIRESTORE}/v1/projects/${PROJECT}/databases/${DATABASE}/documents/${path}`;
const asOwner = { Authorization: 'Bearer owner', 'Content-Type': 'application/json' }; // skips the rules

async function writeDoc(path, fields) {
  const toValue = (v) => (typeof v === 'number' ? { integerValue: String(v) } : { stringValue: v });
  const body = { fields: Object.fromEntries(Object.entries(fields).map(([k, v]) => [k, toValue(v)])) };
  await fetch(docUrl(path), { method: 'PATCH', headers: asOwner, body: JSON.stringify(body) });
}

async function readDoc(path) {
  return (await json(await fetch(docUrl(path), { headers: asOwner }))).fields ?? {};
}

/** The reset emails the Auth emulator would have sent. */
async function sentResetEmails() {
  const result = await json(await fetch(`${AUTH}/emulator/v1/projects/${PROJECT}/oobCodes`));
  return (result.oobCodes ?? []).filter((code) => code.requestType === 'PASSWORD_RESET').map((code) => code.email);
}

/** Signs in with the token the function returned, like signInWithCustomToken in the app. Returns the account id. */
async function signInWithToken(token) {
  const response = await fetch(`${AUTH}/identitytoolkit.googleapis.com/v1/accounts:signInWithCustomToken?key=test`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ token, returnSecureToken: true }),
  });
  const { idToken } = await json(response);
  // The signed-in account is named inside the session token Firebase hands back
  return JSON.parse(Buffer.from(idToken.split('.')[1], 'base64url').toString()).user_id;
}

/** A user who signed up with the current app: the username record holds only the account id. */
async function seedAlice() {
  const uid = await createAccount();
  await writeDoc(`users/${uid}`, { uid, username: 'Alice', username_lowercase: 'alice', role: 'USER' });
  await writeDoc('usernames/alice', { uid });
  return uid;
}

beforeEach(async () => {
  await fetch(`${AUTH}/emulator/v1/projects/${PROJECT}/accounts`, { method: 'DELETE' });
  await fetch(`${FIRESTORE}/emulator/v1/projects/${PROJECT}/databases/${DATABASE}/documents`, { method: 'DELETE' });
});

// ==================================================================== logging in

describe('signInWithUsername', () => {
  test('the right username and password give a token that signs into that account', async () => {
    const uid = await seedAlice();
    const result = await call('signInWithUsername', { username: 'alice', password: PASSWORD });

    assert.ok(result.result?.token, `expected a token, got ${JSON.stringify(result)}`);
    assert.equal(await signInWithToken(result.result.token), uid);
  });

  test('the username can be typed in any capitals, with spaces around it', async () => {
    await seedAlice();
    const result = await call('signInWithUsername', { username: '  ALICE ', password: PASSWORD });
    assert.ok(result.result?.token);
  });

  test('the answer never includes the email', async () => {
    await seedAlice();
    const success = await call('signInWithUsername', { username: 'alice', password: PASSWORD });
    const failure = await call('signInWithUsername', { username: 'alice', password: 'wrong' });
    assert.ok(!JSON.stringify(success).includes(EMAIL));
    assert.ok(!JSON.stringify(failure).includes(EMAIL));
  });

  test('a wrong password is refused', async () => {
    await seedAlice();
    const result = await call('signInWithUsername', { username: 'alice', password: 'wrong password' });
    assert.equal(result.error?.status, 'UNAUTHENTICATED');
    assert.equal(result.result, undefined);
  });

  test("an unknown username gets exactly the same answer, so names can't be tested for existence", async () => {
    await seedAlice();
    const wrongPassword = await call('signInWithUsername', { username: 'alice', password: 'wrong password' });
    const unknownName = await call('signInWithUsername', { username: 'nobody', password: 'wrong password' });
    assert.deepEqual(unknownName, wrongPassword);
    assert.equal(unknownName.error.message, 'Incorrect username or password.');
  });

  test('a missing password or username is refused without checking anything', async () => {
    await seedAlice();
    assert.ok((await call('signInWithUsername', { username: 'alice' })).error);
    assert.ok((await call('signInWithUsername', { password: PASSWORD })).error);
    assert.ok((await call('signInWithUsername', { username: 'alice', password: 42 })).error);
  });

  test("a username record pointing at a deleted account doesn't sign anyone in", async () => {
    await writeDoc('usernames/ghost', { uid: 'deletedUid' });
    const result = await call('signInWithUsername', { username: 'ghost', password: PASSWORD });
    assert.equal(result.error?.status, 'UNAUTHENTICATED');
  });

  test('usernames with a slash (trying to reach another collection) are refused', async () => {
    await seedAlice();
    const result = await call('signInWithUsername', { username: 'alice/../users', password: PASSWORD });
    assert.equal(result.error?.status, 'UNAUTHENTICATED');
  });

  test('logging in removes an email that an older app version stored', async () => {
    const uid = await createAccount();
    await writeDoc(`users/${uid}`, { uid, email: EMAIL, username: 'Alice', username_lowercase: 'alice', role: 'USER' });
    await writeDoc('usernames/alice', { uid, email: EMAIL });

    assert.ok((await call('signInWithUsername', { username: 'alice', password: PASSWORD })).result?.token);
    assert.equal((await readDoc(`users/${uid}`)).email, undefined);
    assert.equal((await readDoc('usernames/alice')).email, undefined);
    assert.equal((await readDoc('usernames/alice')).uid?.stringValue, uid);
  });
});

// ==================================================================== password reset

describe('sendPasswordResetForUsername', () => {
  // The emulator remembers every email it "sent" across tests, so these compare before and after
  test("emails the reset link to the account's address", async () => {
    await seedAlice();
    const before = (await sentResetEmails()).length;
    const result = await call('sendPasswordResetForUsername', { username: 'Alice' });
    assert.deepEqual(result.result, { sent: true });
    assert.deepEqual((await sentResetEmails()).slice(before), [EMAIL]);
  });

  test('an unknown username gets the same answer, and nothing is sent', async () => {
    await seedAlice();
    const before = (await sentResetEmails()).length;
    const result = await call('sendPasswordResetForUsername', { username: 'nobody' });
    assert.deepEqual(result.result, { sent: true });
    assert.equal((await sentResetEmails()).length, before);
  });

  test('the answer never includes the email', async () => {
    await seedAlice();
    const result = await call('sendPasswordResetForUsername', { username: 'alice' });
    assert.ok(!JSON.stringify(result).includes(EMAIL));
  });
});

// ==================================================================== failed-login limit

describe('signInWithUsername: the failed-login limit', () => {
  const MINUTE = 60 * 1000;
  const login = (password, username = 'alice') => call('signInWithUsername', { username, password });

  async function failTimes(count, username = 'alice') {
    const results = [];
    for (let i = 0; i < count; i++) results.push(await login('wrong password', username));
    return results;
  }

  test('4 wrong passwords are still just "incorrect"', async () => {
    await seedAlice();
    for (const result of await failTimes(4)) assert.equal(result.error?.status, 'UNAUTHENTICATED');
  });

  test('the 5th wrong password locks username login, and says to wait or use email', async () => {
    await seedAlice();
    await failTimes(4);
    const fifth = await login('wrong password');
    assert.equal(fifth.error?.status, 'RESOURCE_EXHAUSTED');
    assert.match(fifth.error.message, /Try again in 15 minutes, or log in with your email\./);
  });

  test('while locked, even the correct password is refused', async () => {
    await seedAlice();
    await failTimes(5);
    const result = await login(PASSWORD);
    assert.equal(result.error?.status, 'RESOURCE_EXHAUSTED');
    assert.equal(result.result, undefined);
  });

  test('once the lockout has passed, the correct password works again', async () => {
    const uid = await seedAlice();
    const now = Date.now();
    await writeDoc('login_attempts/alice', { failures: 5, windowStartMs: now - 30 * MINUTE, lockedUntilMs: now - MINUTE });
    const result = await login(PASSWORD);
    assert.equal(await signInWithToken(result.result.token), uid);
  });

  test('a successful login clears the count', async () => {
    await seedAlice();
    await failTimes(3);
    assert.ok((await login(PASSWORD)).result?.token);
    for (const result of await failTimes(4)) assert.equal(result.error?.status, 'UNAUTHENTICATED');
  });

  test('wrong passwords spread over more than 15 minutes don\'t add up', async () => {
    await seedAlice();
    // 4 failures that started 20 minutes ago - the window has passed, so counting starts again
    await writeDoc('login_attempts/alice', { failures: 4, windowStartMs: Date.now() - 20 * MINUTE, lockedUntilMs: 0 });
    assert.equal((await login('wrong password')).error?.status, 'UNAUTHENTICATED');
  });

  test("unknown usernames lock the same way, so a lockout doesn't reveal which names exist", async () => {
    await seedAlice();
    const forReal = [...(await failTimes(5, 'alice'))].map((r) => r.error?.status);
    const forUnknown = [...(await failTimes(5, 'nobody'))].map((r) => r.error?.status);
    assert.deepEqual(forUnknown, forReal);
  });

  test("locking one username doesn't affect anyone else", async () => {
    await seedAlice();
    const bobUid = await createAccount('bob@example.com');
    await writeDoc(`users/${bobUid}`, { uid: bobUid, username: 'bob', username_lowercase: 'bob', role: 'USER' });
    await writeDoc('usernames/bob', { uid: bobUid });

    await failTimes(5, 'alice');
    assert.ok((await login(PASSWORD, 'bob')).result?.token);
  });

  test('"Alice" and "alice" share one count', async () => {
    await seedAlice();
    await failTimes(4, 'ALICE');
    assert.equal((await login('wrong password', ' alice ')).error?.status, 'RESOURCE_EXHAUSTED');
  });
});
