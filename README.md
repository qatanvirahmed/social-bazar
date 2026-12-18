# Social Bazar

Unified monorepo for **Social Bazar** — a community-driven directory and verified-review platform for online Facebook pages and sellers.

## Brand Identity

- **Primary (Orange):** `#EA580C`
- **Secondary (Teal):** `#0F766E`
- **Icons:** SVG / Android VectorDrawable (no emoji icons)
- **Languages:** Default English with in-app Bengali (`bn`) switch

## Monorepo Layout

```text
social-bazar/
├── firebase.json                 # Firebase CLI & Emulator Suite configuration
├── firestore.rules               # Firestore security rules
├── firestore.indexes.json        # Firestore composite indexes
├── storage.rules                 # Cloud Storage security rules
├── storage-lifecycle.json        # 180-day proof auto-delete lifecycle policy
├── .firebaserc.example           # Copy to .firebaserc with your Firebase project ID
├── .github/workflows/ci.yml      # GitHub Actions CI (Functions, Web, Android APK)
├── functions/                    # Cloud Functions Gen 2 (TypeScript, asia-southeast1)
├── admin/                        # Web Admin panel (Next.js, TypeScript, Tailwind CSS)
├── landing/                      # Marketing landing site (Next.js, TypeScript, Tailwind CSS)
├── android/                      # Native Android app (Kotlin, Jetpack Compose, Paging 3)
├── docs/                         # Architecture, Firestore schema, emulator & deploy guides
└── scripts/                      # Maintenance scripts (e.g. set-admin-claim.ts)
```

## Quick Start

### 1. Firebase Functions (`functions/`)
```bash
cd functions
npm install
npm run build
npm test
```

### 2. Web Admin (`admin/`) & Landing (`landing/`)
```bash
cd admin
cp .env.local.example .env.local
npm install
npm run typecheck && npm run build

cd ../landing
npm install
npm run typecheck && npm run build
```

### 3. Android App (`android/`)
Copy `android/app/google-services.json.example` to `android/app/google-services.json` and fill in your Firebase project values (or configure the `GOOGLE_SERVICES_JSON` repository secret for GitHub Actions).

## Cloud CI Workflow (`.github/workflows/ci.yml`)

Every push or pull request to `main` (and manual `workflow_dispatch`) runs three parallel jobs:

1. **Firebase Functions (`functions`):** Installs dependencies on Node 20, builds TypeScript (`npm run build`), and runs Jest tests (`npm test`).
2. **Web Admin & Landing (`web-admin`, `web-landing`):** Installs dependencies on Node 20, runs `npm run typecheck`, and builds both Next.js apps (`npm run build`).
3. **Android Debug APK (`android`):** Sets up JDK 17 and Gradle 8.10.2, uses `GOOGLE_SERVICES_JSON` secret if configured (falling back to `google-services.json.example` for debug builds), runs `assembleDebug`, and uploads `app-debug.apk` as a downloadable GitHub Actions artifact — no local Android Studio required.

## Docs

- [Backend Overview](docs/BACKEND_README.md)
- [Firestore Schema](docs/FIRESTORE_SCHEMA.md)
- [Emulator & Deploy Guide](docs/EMULATOR_AND_DEPLOY.md)
- [Android Guide](android/README.md)
