# Firestore Schema, Security & TTL Documentation

All collections follow a zero-`get()` security rules design using Firebase Auth Custom Claims (`request.auth.token.admin == true`).

## Collections Overview

| Collection | Access Pattern | Key Purpose |
| --- | --- | --- |
| `meta/home_feed` | Public read, server/admin write | Pre-computed Top Rated, Most Liked, Sponsored, New Emerging, Recommended sections (1 read per home open) |
| `page_slugs/{normalizedFbKey}` | Public read/check, server write only | O(1) duplicate Facebook page lookup |
| `pages/{pageId}` | Public read, admin/server write | Approved business pages with Bayesian weighted ratings |
| `page_submissions/{submissionId}` | Owner/admin read, server write | Pending and rejected page submissions |
| `reviews/{reviewId}` | Public read (`visibility == 'public'`), server write | Instant public reviews + proof verification status |
| `proof_hashes/{sha256}` | Admin read, server write | Permanent SHA-256 deduplication index (preserved after 180-day Storage image deletion) |
| `users/{uid}` | Owner/admin read, server write | User profile, spendable balance, lifetime points, level, badges |
| `points_ledger/{entryId}` | Owner/admin read, server append-only | Immutable redemption-ready point transaction ledger |
| `ad_rewards/{uid}_{YYYY-MM-DD}` | Admin read, server write | Daily Rewarded Ad cap tracker (`Asia/Dhaka` date string, max 3/day) |
| `daily_caps/{uid}_{YYYY-MM-DD}` | Admin read, server write | Daily unconfirmed review points cap tracker (`Asia/Dhaka`, max 5/day) |
| `disputes/{disputeId}` | Reporter/admin read, server write | Review report/dispute moderation queue |
| `leaderboards/{YYYY-MM}` | Public read, server write | Monthly Top 50 contributor rankings |
| `import_jobs/{jobId}` | Admin read, server write | Audit log for CSV bulk uploads (400-write batching) |
| `rate_limits/{limitId}` | Server only | Request throttling documents (TTL-enabled on `expiresAt`) |
| `claim_codes/{codeId}` | Admin read, server write | Phase 2 redemption/business claim codes (TTL-enabled on `expiresAt`) |

## TTL Policies (`firestore.indexes.json` -> `fieldOverrides`)

Firestore TTL policies automatically purge expired documents with no Cloud Function execution cost:

1. **`rate_limits`** — Field: `expiresAt` (`Timestamp`)
   - Recommended expiry: `now + 1 hour` to `now + 24 hours` depending on limiter window.
2. **`claim_codes`** (Phase 2) — Field: `expiresAt` (`Timestamp`)
   - Recommended expiry: `now + 7 days` for business ownership verification codes or `now + 30 days` for reward redemption vouchers.
   - Store `status: 'pending' | 'claimed'` and `targetId` (pageId or rewardId) alongside `expiresAt`.

Verify TTL status in Firebase Console or via CLI:
```bash
gcloud firestore fields ttls list --database="(default)"
```

## Storage Lifecycle (`proofs/`)

Path format: `proofs/{YYYY-MM}/{reviewId}.webp`
- Security rule: Admin-only read, authenticated create (`image/webp`, `<= 300 KB`), zero public read.
- Lifecycle rule (`storage-lifecycle.json`): Auto-deletes objects under `proofs/` older than **180 days**.
- **`proof_hashes/{sha256}` in Firestore is NOT deleted**, preventing reuse of old proof screenshots even after the image file expires.
