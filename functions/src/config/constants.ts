export const REGION = 'asia-southeast1' as const;
export const MIN_INSTANCES = 0 as const;

export const DHAKA_TIMEZONE = 'Asia/Dhaka' as const;

export const COLLECTIONS = {
  META: 'meta',
  PAGE_SLUGS: 'page_slugs',
  PAGES: 'pages',
  PAGE_SUBMISSIONS: 'page_submissions',
  REVIEWS: 'reviews',
  PROOF_HASHES: 'proof_hashes',
  USERS: 'users',
  POINTS_LEDGER: 'points_ledger',
  AD_REWARDS: 'ad_rewards',
  DAILY_CAPS: 'daily_caps',
  DISPUTES: 'disputes',
  LEADERBOARDS: 'leaderboards',
  RATE_LIMITS: 'rate_limits',
  CLAIM_CODES: 'claim_codes',
  IMPORT_JOBS: 'import_jobs',
} as const;

export const HOME_FEED_DOC_ID = 'home_feed';
export const HOME_FEED_SECTION_LIMIT = 20;

export const PROOF_WEIGHTS = {
  verified: 1.5,
  submitted_proof: 1.0,
  unconfirmed: 0.3,
} as const;

export const BAYESIAN_CONFIG = {
  /** Prior weight (m): minimum weighted vote volume to trust a page's own mean. */
  PRIOR_WEIGHT_M: 5.0,
  /** Fallback global mean (C) when fewer than 1 review exists across the catalog. */
  DEFAULT_GLOBAL_MEAN_C: 3.5,
} as const;

export const POINTS_MODEL = {
  PAGE_APPROVED: 50,
  REVIEW_PROOF_SUBMIT: 10,
  REVIEW_PROOF_APPROVED_BONUS: 15, // Total verified review = 10 + 15 = 25
  REVIEW_PROOF_REJECTED_DEDUCTION: -10,
  REVIEW_UNCONFIRMED: 5,
  REVIEW_UNCONFIRMED_DAILY_CAP: 5,
  REWARDED_AD_POINTS: 5,
  REWARDED_AD_DAILY_CAP: 3,
} as const;

export const LEVELS = [
  { level: 1, label: 'L1', minPoints: 0, maxPoints: 99 },
  { level: 2, label: 'L2', minPoints: 100, maxPoints: 299 },
  { level: 3, label: 'L3', minPoints: 300, maxPoints: 699 },
  { level: 4, label: 'L4', minPoints: 700, maxPoints: 1499 },
  { level: 5, label: 'L5', minPoints: 1500, maxPoints: Infinity },
] as const;

export const BADGE_IDS = {
  TRUSTED_REVIEWER: 'Trusted Reviewer',
  TOP_CONTRIBUTOR: 'Top Contributor',
} as const;

export const BADGE_THRESHOLDS = {
  TRUSTED_REVIEWER_MIN_VERIFIED: 5,
  TOP_CONTRIBUTOR_MIN_APPROVED_PAGES: 5,
  TOP_CONTRIBUTOR_LEADERBOARD_RANK: 10,
} as const;

export const CSV_BATCH_SIZE = 400; // Safe margin below Firestore's 500-op batch limit
export const MAX_PROOF_SIZE_BYTES = 300 * 1024;
export const DELETED_USER_DISPLAY_NAME = 'Deleted User';
export const DELETED_USER_ID = 'deleted_user';
