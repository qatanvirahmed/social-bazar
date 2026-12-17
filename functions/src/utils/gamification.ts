import { BADGE_IDS, BADGE_THRESHOLDS, LEVELS, POINTS_MODEL } from '../config/constants';

export interface LevelInfo {
  level: number;
  label: string;
}

export interface BadgeStats {
  verifiedReviewsCount: number;
  rejectedProofsCount: number;
  approvedPagesCount: number;
  isTop10Contributor: boolean;
}

/**
 * Computes user level from lifetime points:
 * L1: 0-99, L2: 100-299, L3: 300-699, L4: 700-1499, L5: 1500+
 */
export function calculateLevel(lifetimePoints: number): LevelInfo {
  const safePoints = Math.max(0, lifetimePoints);
  for (const tier of LEVELS) {
    if (safePoints >= tier.minPoints && safePoints <= tier.maxPoints) {
      return { level: tier.level, label: tier.label };
    }
  }
  return { level: 5, label: 'L5' };
}

/**
 * Evaluates eligible gamification badges:
 * - Trusted Reviewer: 5+ verified reviews AND 0 rejected proofs
 * - Top Contributor: 5+ approved pages OR monthly leaderboard Top 10
 */
export function evaluateBadges(stats: BadgeStats): string[] {
  const badges: string[] = [];

  if (
    stats.verifiedReviewsCount >= BADGE_THRESHOLDS.TRUSTED_REVIEWER_MIN_VERIFIED &&
    stats.rejectedProofsCount === 0
  ) {
    badges.push(BADGE_IDS.TRUSTED_REVIEWER);
  }

  if (
    stats.approvedPagesCount >= BADGE_THRESHOLDS.TOP_CONTRIBUTOR_MIN_APPROVED_PAGES ||
    stats.isTop10Contributor
  ) {
    badges.push(BADGE_IDS.TOP_CONTRIBUTOR);
  }

  return badges;
}

export interface RewardedAdCapDecision {
  allowed: boolean;
  newCount: number;
  pointsToAward: number;
  reason?: string;
}

/**
 * Pure validator for the Daily Rewarded Ad cap (max 3 ads/day in Asia/Dhaka).
 * Blocks the 4th+ attempt server-side.
 */
export function evaluateRewardedAdClaim(
  existingCountForDhakaDate: number,
  dhakaDate: string,
): RewardedAdCapDecision {
  const safeExisting = Math.max(0, existingCountForDhakaDate);
  if (safeExisting >= POINTS_MODEL.REWARDED_AD_DAILY_CAP) {
    return {
      allowed: false,
      newCount: safeExisting,
      pointsToAward: 0,
      reason: `Daily rewarded ad limit (${POINTS_MODEL.REWARDED_AD_DAILY_CAP}/day) reached for ${dhakaDate} (Asia/Dhaka).`,
    };
  }
  return {
    allowed: true,
    newCount: safeExisting + 1,
    pointsToAward: POINTS_MODEL.REWARDED_AD_POINTS,
  };
}

/**
 * Pure validator for unconfirmed review daily point cap (max 5/day for points).
 * Reviews are still published publicly even after the daily point cap is reached.
 */
export function evaluateUnconfirmedReviewPoints(existingAwardedToday: number): number {
  if (existingAwardedToday >= POINTS_MODEL.REVIEW_UNCONFIRMED_DAILY_CAP) {
    return 0;
  }
  return POINTS_MODEL.REVIEW_UNCONFIRMED;
}
