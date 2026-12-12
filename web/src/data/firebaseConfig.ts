import { initializeApp, getApps, getApp, FirebaseApp } from 'firebase/app';
import { getFirestore, Firestore } from 'firebase/firestore';

export interface MaxTrackFirebaseEnv {
  apiKey: string;
  authDomain: string;
  projectId: string;
  storageBucket: string;
  messagingSenderId: string;
  appId: string;
  databaseId: string;
  workspaceId: string;
}

export function readFirebaseEnv(): MaxTrackFirebaseEnv {
  return {
    apiKey: (import.meta.env.VITE_FIREBASE_API_KEY || '').trim(),
    authDomain: (import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || 'gen-lang-client-0172212176.firebaseapp.com').trim(),
    projectId: (import.meta.env.VITE_FIREBASE_PROJECT_ID || 'gen-lang-client-0172212176').trim(),
    storageBucket: (import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || 'gen-lang-client-0172212176.firebasestorage.app').trim(),
    messagingSenderId: (import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || '426559544663').trim(),
    appId: (import.meta.env.VITE_FIREBASE_APP_ID || '').trim(),
    databaseId: (
      import.meta.env.VITE_FIRESTORE_DATABASE_ID ||
      'ai-studio-android-maxtrack-9f29afcc-dc14-4862-af91-07cf632dbfd3'
    ).trim(),
    workspaceId: (
      import.meta.env.VITE_MAXTRACK_WORKSPACE_ID || 'maxtrack_dgl_phase1_trial_9f29afcc'
    ).trim()
  };
}

export function isFirebaseConfigured(env: MaxTrackFirebaseEnv = readFirebaseEnv()): boolean {
  return Boolean(
    env.apiKey &&
      !env.apiKey.startsWith('YOUR_') &&
      env.projectId &&
      env.appId &&
      !env.appId.startsWith('YOUR_')
  );
}

let cachedApp: FirebaseApp | null = null;
let cachedDb: Firestore | null = null;

export function getSharedFirestore(): { db: Firestore; workspaceId: string; databaseId: string } {
  const env = readFirebaseEnv();
  if (!cachedApp) {
    cachedApp = getApps().length
      ? getApp()
      : initializeApp({
          apiKey: env.apiKey,
          authDomain: env.authDomain,
          projectId: env.projectId,
          storageBucket: env.storageBucket,
          messagingSenderId: env.messagingSenderId,
          appId: env.appId
        });
  }
  if (!cachedDb) {
    cachedDb = getFirestore(cachedApp, env.databaseId);
  }
  return {
    db: cachedDb,
    workspaceId: env.workspaceId,
    databaseId: env.databaseId
  };
}
