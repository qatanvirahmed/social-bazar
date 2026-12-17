import { BAYESIAN_CONFIG, PROOF_WEIGHTS } from '../config/constants';
import { ProofStatus } from '../types/models';

export interface RatingEntry {
  rating: number; // 1..5
  proofStatus: ProofStatus;
}

export interface WeightedRatingResult {
  reviewCount: number;
  verifiedReviewCount: number;
  weightedVoteSum: number;
  weightedScoreSum: number;
  rawWeightedAverage: number;
  weightedRating: number;
}

/**
 * Maps a review's proof verification status to its voting weight.
 * - verified: 1.5
 * - submitted_proof: 1.0
 * - unconfirmed: 0.3
 * - rejected: 0 (excluded from trusted rating weight)
 */
export function getProofWeight(status: ProofStatus): number {
  switch (status) {
    case 'verified':
      return PROOF_WEIGHTS.verified;
    case 'submitted_proof':
      return PROOF_WEIGHTS.submitted_proof;
    case 'unconfirmed':
      return PROOF_WEIGHTS.unconfirmed;
    case 'rejected':
      return 0;
  }
}

/**
 * Computes Bayesian-smoothed score:
 *   WR = (v / (v + m)) * R + (m / (v + m)) * C
 *
 * Where:
 *   v = weighted vote sum for the page
 *   R = raw weighted average rating for the page
 *   m = minimum prior weight (default 5.0)
 *   C = global mean rating across all approved pages (default 3.5)
 */
export function computeBayesianScore(
  weightedVoteSum: number,
  rawWeightedAverage: number,
  globalMeanC: number = BAYESIAN_CONFIG.DEFAULT_GLOBAL_MEAN_C,
  priorWeightM: number = BAYESIAN_CONFIG.PRIOR_WEIGHT_M,
): number {
  if (weightedVoteSum <= 0 || priorWeightM < 0) {
    return roundTo2(globalMeanC);
  }
  const denominator = weightedVoteSum + priorWeightM;
  const smoothed =
    (weightedVoteSum / denominator) * rawWeightedAverage +
    (priorWeightM / denominator) * globalMeanC;
  return roundTo2(smoothed);
}

/**
 * Aggregates a list of reviews into weighted rating components + Bayesian smoothed score.
 */
export function computeWeightedRatingFromReviews(
  reviews: RatingEntry[],
  globalMeanC: number = BAYESIAN_CONFIG.DEFAULT_GLOBAL_MEAN_C,
  priorWeightM: number = BAYESIAN_CONFIG.PRIOR_WEIGHT_M,
): WeightedRatingResult {
  let reviewCount = 0;
  let verifiedReviewCount = 0;
  let weightedVoteSum = 0;
  let weightedScoreSum = 0;

  for (const review of reviews) {
    const weight = getProofWeight(review.proofStatus);
    if (weight <= 0) {
      continue;
    }
    const clampedRating = Math.min(5, Math.max(1, review.rating));
    reviewCount += 1;
    if (review.proofStatus === 'verified') {
      verifiedReviewCount += 1;
    }
    weightedVoteSum += weight;
    weightedScoreSum += clampedRating * weight;
  }

  const rawWeightedAverage =
    weightedVoteSum > 0 ? weightedScoreSum / weightedVoteSum : globalMeanC;
  const weightedRating = computeBayesianScore(
    weightedVoteSum,
    rawWeightedAverage,
    globalMeanC,
    priorWeightM,
  );

  return {
    reviewCount,
    verifiedReviewCount,
    weightedVoteSum: roundTo2(weightedVoteSum),
    weightedScoreSum: roundTo2(weightedScoreSum),
    rawWeightedAverage: roundTo2(rawWeightedAverage),
    weightedRating,
  };
}

/**
 * Computes global mean C across pages that have positive weighted vote volume.
 */
export function computeGlobalMeanC(
  pages: Array<{ weightedVoteSum: number; weightedScoreSum: number }>,
  fallback: number = BAYESIAN_CONFIG.DEFAULT_GLOBAL_MEAN_C,
): number {
  let totalVotes = 0;
  let totalScore = 0;

  for (const page of pages) {
    if (page.weightedVoteSum > 0) {
      totalVotes += page.weightedVoteSum;
      totalScore += page.weightedScoreSum;
    }
  }

  if (totalVotes <= 0) {
    return fallback;
  }
  return roundTo2(totalScore / totalVotes);
}

/**
 * Computes a blended Recommended score combining Bayesian weighted rating,
 * likes engagement (log-scaled), and verified review density.
 */
export function computeRecommendedScore(input: {
  weightedRating: number;
  likeCount: number;
  verifiedReviewCount: number;
  isEmerging: boolean;
}): number {
  const likeBoost = Math.log10(Math.max(0, input.likeCount) + 1) * 0.35;
  const verifiedBoost = Math.min(input.verifiedReviewCount * 0.05, 0.5);
  const emergingBoost = input.isEmerging ? 0.15 : 0;
  return roundTo2(input.weightedRating + likeBoost + verifiedBoost + emergingBoost);
}

function roundTo2(value: number): number {
  return Math.round(value * 100) / 100;
}
