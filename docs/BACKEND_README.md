# Social Bazar — Firebase Backend Package (MVP + Emulator-Ready)

Production-ready Firebase configuration, zero-`get()` Security Rules, Storage lifecycle policy, and **Cloud Functions Gen 2 (`asia-southeast1`, `minInstances: 0`)** in strict TypeScript.

## Architecture Highlights
- **Custom Claims RBAC**: All Firestore & Storage rules check `request.auth.token.admin == true` with **zero `get()` calls**.
- **O(1) Duplicate Prevention**: Canonical Facebook URL normalizer (`m.facebook.com`, `fb.com`, tracking params stripped, `profile.php?id=` preserved) backed by `page_slugs/{normalizedFbKey}`.
- **1-Read Home Feed**: Pre-computed `meta/home_feed` document aggregating Top Rated (Weighted Rating `1.5` / `1.0` / `0.3` + Bayesian smoothing), Most Liked, Sponsored, New Emerging, and Recommended.
- **Instant Reviews + Proof Deduplication**: Public reviews publish immediately; proof uploads enforce WebP `<= 300 KB` in Storage (`proofs/{YYYY-MM}/{reviewId}.webp`, Admin-only read, 180-day auto-delete) and permanent SHA-256 deduplication in `proof_hashes/{sha256}`.
- **Balanced Gamification Ledger**: Immutable `points_ledger` transactions (`+50` approved page, `+10`/`+15`/`-10` proof reviews, `+5` unconfirmed capped at 5/day, `+5` rewarded ad capped at 3/day strictly validated in `Asia/Dhaka`), levels L1–L5, badges (`Trusted Reviewer`, `Top Contributor`), and scheduled monthly leaderboard rollup.
- **Play Store Account Deletion**: Anonymizes approved pages & reviews to `Deleted User`, scrubs PII, deletes Auth account, and provides admin permanent purge endpoint for `Deleted User` content.
- **Bulk CSV Import**: Duplicate URL preview + 400-write Firestore batch commit helper (`200 pages × 2 docs = 400 writes`).

## Quick Start
See [docs/EMULATOR_AND_DEPLOY.md](docs/EMULATOR_AND_DEPLOY.md) and [docs/FIRESTORE_SCHEMA.md](docs/FIRESTORE_SCHEMA.md).

```bash
cd functions
npm install && npm run build && npm test
cd ..
firebase emulators:start --project demo-social-bazar
```
