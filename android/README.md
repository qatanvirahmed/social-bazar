# Social Bazar — Native Android MVP (`android/`)

Native Android client for **Social Bazar** built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Paging 3**, and **Firebase SDKs** (Emulator Suite ready).

## Tech Stack & Branding
- **Primary Color**: Orange `#EA580C`
- **Secondary / Accent Color**: Teal `#0F766E`
- **Icons**: 100% clean `VectorDrawable` XML (no emoji icons anywhere in UI)
- **Localization**: Default English (`res/values/strings.xml`) + complete Bengali (`res/values-bn/strings.xml`), switched in-app via `AppCompatDelegate.setApplicationLocales()` (`LocaleManager.kt`)
- **Offline Cache**: 50 MB Firestore persistent offline cache configured in `FirebaseConfig.kt`

## Quick Start & Gradle Setup

1. **Open in Android Studio** (Ladybug / Hedgehog or newer, JDK 17, compileSdk 35, minSdk 24).
2. **Firebase Config**:
   - Copy `app/google-services.json.example` to `app/google-services.json` and fill in your Firebase project values (or use a dummy demo project when running strictly against the local Emulator Suite).
3. **OAuth Placeholders** (`res/values/strings.xml` and `res/values-bn/strings.xml`):
   - Replace `google_web_client_id` with your Firebase Web Client ID for Google Sign-In.
   - Replace `facebook_app_id` and `facebook_client_token` with your Meta Developer App values.
   - Facebook Login requests `public_profile` and `email` only. If Facebook returns no email, the user can still sign in gracefully (`hasFacebookNoEmail = true`).
   - **Auto-merge note**: Set Firebase Console Auth to *"One account per email address"*. On `FirebaseAuthUserCollisionException`, prompt sign-in with the existing provider and link credentials via `currentUser.linkWithCredential(...)`.
4. **AdMob IDs**:
   - `AndroidManifest.xml` uses Google's official test App ID (`ca-app-pub-3940256099942544~3347511713`). Swap with production IDs before Play Store release.

## Firebase Emulator Suite Configuration

Debug builds automatically route Firebase SDKs to the Android Emulator loopback host **`10.0.2.2`** via `BuildConfig`:

| Service | Emulator Host | Port |
| --- | --- | --- |
| Auth | `10.0.2.2` | `9099` |
| Firestore | `10.0.2.2` | `8080` |
| Storage | `10.0.2.2` | `9199` |
| Cloud Functions (`asia-southeast1`) | `10.0.2.2` | `5001` |

To start emulators from the monorepo root:
```bash
firebase emulators:start
```
Release builds automatically set `USE_FIREBASE_EMULATOR = false` and connect to production Firebase.

For testing on a **physical device**, change `EMULATOR_HOST` in `app/build.gradle.kts` to your machine's LAN IP (e.g., `192.168.1.x`).

## Firestore & Storage Paths Used
- `meta/home_feed` — Single-document pre-computed feed (`topRated`, `mostLiked`, `sponsored`, `newEmerging`, `recommended`) to minimize reads.
- `page_slugs/{normalizedFbKey}` — O(1) duplicate Facebook URL lookup.
- `pages/{pageId}` — Approved Facebook commerce pages (queried via Paging 3).
- `pages/{pageId}/reviews/{reviewId}` — Public reviews with 3 verification states: `PROOF_PENDING`, `VERIFIED`, `UNCONFIRMED`.
- `page_submissions/{submissionId}` — User submissions (`PENDING`, `APPROVED`, `REJECTED`).
- `reports/{reportId}` — User page reports/disputes.
- `users/{uid}` (+ `favorites/`, `alerts/`) — User profiles, points, badges, daily rewarded ad counter, saved pages, and notifications.
- `proofs/{YYYY-MM}/{reviewId}.webp` — Private admin-only Storage path for WebP-compressed (<300 KB, EXIF-stripped) review proofs with `sha256` custom metadata.

## Balanced Gamification Rules (`GamificationCalculator.kt`)
- Approved unique new page submission: **+50 pts**
- Verified review: **+25 pts** (+10 on proof submit, +15 on admin approve; **-10** deduction if fake/rejected)
- Unconfirmed review (no proof): **+5 pts** (daily cap: 5/day)
- Daily rewarded ad: **+5 pts/ad** (max **3/day**, Asia/Dhaka date enforced server-side)
- Levels: **L1** (0–99), **L2** (100–299), **L3** (300–699), **L4** (700–1499), **L5** (1500+)
- Badges: **Trusted Reviewer** (5+ verified reviews, 0 rejected proofs), **Top Contributor** (5+ approved pages or monthly Top 10)

## VectorDrawable (`res/drawable/`) Icon Mapping

| File | Usage |
| --- | --- |
| `ic_social_bazar_logo.xml` | Orange/Teal split shopping bag brand mark (Splash, Onboarding, Auth, App Icon) |
| `ic_home.xml` | Bottom nav — Home |
| `ic_trending.xml` | Bottom nav — Trending |
| `ic_alerts.xml` | Bottom nav — Alerts |
| `ic_favorite_border.xml` | Bottom nav — Favorites & unsaved state |
| `ic_favorite_filled.xml` | Page Detail saved Favorite state |
| `ic_profile.xml` | Bottom nav — Profile |
| `ic_search.xml` | Home & All Pages search bar |
| `ic_verified.xml` | `Verified Review` badge & unlocked contributor badges |
| `ic_proof_pending.xml` | `Submitted Proof for Review` badge |
| `ic_unconfirmed.xml` | `Not Verified / Unconfirmed` badge & disclaimer icon |
| `ic_phone.xml` | Page Detail Call quick action |
| `ic_whatsapp.xml` | Page Detail WhatsApp quick action |
| `ic_facebook.xml` | Page Detail FB deep link & Auth Facebook Login button |
| `ic_report.xml` | Page Detail Report / Dispute action |
| `ic_add.xml` | Home Submit Page action |
| `ic_star_filled.xml` | Filled star rating |
| `ic_star_outline.xml` | Empty star / No review yet state |
| `ic_upload.xml` | Cover photo & private proof upload |
| `ic_language.xml` | Profile EN/BN language switcher |
| `ic_trophy.xml` | Leaderboard & Onboarding gamification slide |
| `ic_google.xml` | Auth Google Sign-In button |
| `ic_delete.xml` | Play Store compliant Account Deletion action |

## Play Store Compliance Notes
- **Account Deletion**: Profile → Delete Account invokes `deleteUserAccount` Cloud Function (deleting login & PII while anonymizing public reviews as `"Deleted User"`), with a client fallback for local emulator testing.
- **Instant Publish Warning**: `WriteReviewScreen` displays an explicit responsibility notice before publishing reviews.
