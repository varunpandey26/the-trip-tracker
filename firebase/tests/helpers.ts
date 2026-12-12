/* Shared setup for the emulator tests. The project is a demo- project, so nothing real is touched. */
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { initializeTestEnvironment, type RulesTestEnvironment } from '@firebase/rules-unit-testing';
import { deleteApp, initializeApp, type FirebaseApp } from 'firebase/app';
import { GoogleAuthProvider, connectAuthEmulator, getAuth, signInWithCredential } from 'firebase/auth';
import { connectFirestoreEmulator, getFirestore, type Firestore } from 'firebase/firestore';
import { connectFunctionsEmulator, getFunctions, httpsCallable } from 'firebase/functions';

export const PROJECT = 'demo-trip-tracker';
const HOST = '127.0.0.1';

export async function testEnvironment(): Promise<RulesTestEnvironment> {
  // Compiled to firebase/tests/lib/, so the rules are two folders up.
  const rules = (name: string) => readFileSync(join(__dirname, '..', '..', name), 'utf8');
  return initializeTestEnvironment({
    projectId: PROJECT,
    firestore: { host: HOST, port: 8080, rules: rules('firestore.rules') },
    storage: { host: HOST, port: 9199, rules: rules('storage.rules') },
  });
}

export interface Client {
  uid: string;
  db: Firestore;
  call<T = Record<string, unknown>>(name: string, data?: unknown): Promise<T>;
  close(): Promise<void>;
}

let counter = 0;

/** A phone signed in with a (fake) Google account on the Auth emulator. */
export async function signIn(name: string): Promise<Client> {
  const app: FirebaseApp = initializeApp({ projectId: PROJECT, apiKey: 'demo-key', appId: 'demo' }, `${name}-${++counter}`);
  const auth = getAuth(app);
  connectAuthEmulator(auth, `http://${HOST}:9099`, { disableWarnings: true });
  const sub = `${name.toLowerCase()}-${counter}-${Date.now()}`;
  const token = JSON.stringify({ sub, email: `${sub}@example.com`, name, email_verified: true });
  const user = (await signInWithCredential(auth, GoogleAuthProvider.credential(token))).user;

  const db = getFirestore(app);
  connectFirestoreEmulator(db, HOST, 8080);
  const functions = getFunctions(app, 'asia-south1');
  connectFunctionsEmulator(functions, HOST, 5001);
  return {
    uid: user.uid,
    db,
    async call<T>(fn: string, data?: unknown) {
      return (await httpsCallable(functions, fn)(data ?? {})).data as T;
    },
    close: () => deleteApp(app),
  };
}

/** The Firebase error code of a failed promise, e.g. "functions/not-found" or "permission-denied". */
export async function errorCode(p: Promise<unknown>): Promise<string> {
  try {
    await p;
  } catch (e) {
    return (e as { code?: string }).code ?? String(e);
  }
  return 'no error';
}
