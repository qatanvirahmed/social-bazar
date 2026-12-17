import { setGlobalOptions } from 'firebase-functions/v2';
import { MIN_INSTANCES, REGION } from './config/constants';

// Enforce Gen 2 defaults across every exported function: asia-southeast1, minInstances: 0
setGlobalOptions({
  region: REGION,
  minInstances: MIN_INSTANCES,
});

// Pages & O(1) duplicate checks
export {
  checkPageDuplicate,
  submitPage,
  adminReviewPageSubmission,
  onPageWriteSyncSlug,
} from './functions/pages';

// Reviews, SHA-256 proof deduplication, disputes & proof moderation
export {
  submitReview,
  submitReviewProof,
  reportReview,
  adminReviewProof,
} from './functions/reviews';

// Home Feed pre-computation (meta/home_feed)
export {
  refreshHomeFeedScheduled,
  refreshHomeFeed,
} from './functions/homeFeed';

// Gamification & Asia/Dhaka Rewarded Ad daily cap
export {
  claimDailyRewardedAd,
  getUserPointsSummary,
} from './functions/gamification';

// Play Store compliant Account Deletion & Admin permanent purge
export {
  deleteMyAccount,
  adminPurgeDeletedUserContent,
} from './functions/account';

// CSV bulk import (400-write batching + duplicate URL preview)
export {
  previewCsvPagesImport,
  commitCsvPagesImport,
} from './functions/csvImport';

// Scheduled monthly leaderboard rollup
export { monthlyLeaderboardRollup } from './functions/leaderboard';
