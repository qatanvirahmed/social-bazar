# Emulator Suite & Production Deployment Guide

## 1. Prerequisites
- Node.js **20+** (`engines.node: "20"`)
- Java **11+** (required by Firebase Firestore/Storage Emulators)
- Firebase CLI: `npm install -g firebase-tools`

## 2. Install Dependencies, Build & Test
```bash
cd functions
npm install
npm run lint
npm run build
npm test
```

## 3. Run Locally with Firebase Emulator Suite
From the repository root:
```bash
cp .firebaserc.example .firebaserc
# Edit .firebaserc with your Firebase project ID (or use a demo ID for offline emulation)

firebase emulators:start --project demo-social-bazar
```

Emulator ports (configured in `firebase.json`):
- Auth Emulator: `http://127.0.0.1:9099`
- Functions Emulator: `http://127.0.0.1:5001`
- Firestore Emulator: `http://127.0.0.1:8080`
- Storage Emulator: `http://127.0.0.1:9199`
- Emulator UI: `http://127.0.0.1:4000`

### Testing Admin Calls in Emulator
In Emulator UI -> **Authentication**, create a user and add Custom Claims JSON:
```json
{ "admin": true }
```

## 4. Production Deployment
```bash
firebase login
firebase use <YOUR_FIREBASE_PROJECT_ID>

# Deploy rules, indexes (including TTL overrides), and Cloud Functions Gen 2 (asia-southeast1)
firebase deploy --only firestore:rules,firestore:indexes,storage,functions
```

## 5. Apply 180-Day Proof Auto-Delete Lifecycle Rule
```bash
gsutil lifecycle set storage-lifecycle.json gs://<YOUR_FIREBASE_PROJECT_ID>.firebasestorage.app
gsutil lifecycle get gs://<YOUR_FIREBASE_PROJECT_ID>.firebasestorage.app
```

## 6. Grant Admin Custom Claim in Production
```bash
export GOOGLE_APPLICATION_CREDENTIALS="/path/to/serviceAccountKey.json"
npx ts-node scripts/set-admin-claim.ts <USER_UID> grant
```
The user must sign out and sign back in (or call `getIdToken(true)`) so the refreshed JWT contains `admin: true`.
