"use client";

import { getApps, initializeApp, FirebaseApp } from "firebase/app";
import { getAuth, connectAuthEmulator, Auth } from "firebase/auth";
import { getFirestore, connectFirestoreEmulator, Firestore } from "firebase/firestore";
import { getStorage, connectStorageEmulator, StorageReference, FirebaseStorage, ref, getDownloadURL } from "firebase/storage";
import { getFunctions, connectFunctionsEmulator, Functions } from "firebase/functions";

const firebaseConfig = {
  apiKey: process.env.NEXT_PUBLIC_FIREBASE_API_KEY ?? "",
  authDomain: process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN ?? "",
  projectId: process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID ?? "",
  storageBucket: process.env.NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET ?? "",
  messagingSenderId: process.env.NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID ?? "",
  appId: process.env.NEXT_PUBLIC_FIREBASE_APP_ID ?? "",
};

const REGION = process.env.NEXT_PUBLIC_FIREBASE_REGION ?? "asia-southeast1";
const EMULATOR_STORAGE_KEY = "sb_admin_use_emulators";

export function isFirebaseConfigured(): boolean {
  return Boolean(firebaseConfig.apiKey && firebaseConfig.projectId);
}

export function getEmulatorModePreference(): boolean {
  if (typeof window !== "undefined") {
    const stored = window.localStorage.getItem(EMULATOR_STORAGE_KEY);
    if (stored === "true") return true;
    if (stored === "false") return false;
  }
  return process.env.NEXT_PUBLIC_USE_EMULATORS === "true";
}

export function setEmulatorModePreference(enabled: boolean): void {
  if (typeof window !== "undefined") {
    window.localStorage.setItem(EMULATOR_STORAGE_KEY, enabled ? "true" : "false");
  }
}

let cachedApp: FirebaseApp | null = null;
let cachedAuth: Auth | null = null;
let cachedDb: Firestore | null = null;
let cachedStorage: FirebaseStorage | null = null;
let cachedFunctions: Functions | null = null;
let emulatorsConnected = false;

export interface FirebaseBundle {
  app: FirebaseApp;
  auth: Auth;
  db: Firestore;
  storage: FirebaseStorage;
  functions: Functions;
  usingEmulators: boolean;
}

export function getFirebaseClient(): FirebaseBundle | null {
  if (!isFirebaseConfigured()) return null;

  if (!cachedApp) {
    cachedApp = getApps().length > 0 ? getApps()[0] : initializeApp(firebaseConfig);
    cachedAuth = getAuth(cachedApp);
    cachedDb = getFirestore(cachedApp);
    cachedStorage = getStorage(cachedApp);
    cachedFunctions = getFunctions(cachedApp, REGION);
  }

  const useEmulators = getEmulatorModePreference();
  if (useEmulators && !emulatorsConnected && typeof window !== "undefined") {
    try {
      connectAuthEmulator(cachedAuth!, "http://127.0.0.1:9099", { disableWarnings: true });
      connectFirestoreEmulator(cachedDb!, "127.0.0.1", 8080);
      connectStorageEmulator(cachedStorage!, "127.0.0.1", 9199);
      connectFunctionsEmulator(cachedFunctions!, "127.0.0.1", 5001);
      emulatorsConnected = true;
    } catch {
      // Emulators may already be attached on HMR reload.
    }
  }

  return {
    app: cachedApp,
    auth: cachedAuth!,
    db: cachedDb!,
    storage: cachedStorage!,
    functions: cachedFunctions!,
    usingEmulators: useEmulators,
  };
}

/**
 * Resolves a private proof screenshot from Storage (`proofs/{YYYY-MM}/{reviewId}.webp`).
 * Admin custom claim `admin == true` is required by Storage security rules.
 */
export async function resolveProofSignedUrl(proofPath: string): Promise<string | null> {
  const bundle = getFirebaseClient();
  if (!bundle) return null;
  try {
    const fileRef: StorageReference = ref(bundle.storage, proofPath);
    return await getDownloadURL(fileRef);
  } catch {
    return null;
  }
}
