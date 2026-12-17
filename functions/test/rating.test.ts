import {
  computeBayesianScore,
  computeGlobalMeanC,
  computeRecommendedScore,
  computeWeightedRatingFromReviews,
  getProofWeight,
} from '../src/utils/rating';

describe('Weighted Rating + Bayesian Smoothing', () => {
  test('uses exact weights: verified 1.5, submitted_proof 1.0, unconfirmed 0.3, rejected 0', () => {
    expect(getProofWeight('verified')).toBe(1.5);
    expect(getProofWeight('submitted_proof')).toBe(1.0);
    expect(getProofWeight('unconfirmed')).toBe(0.3);
    expect(getProofWeight('rejected')).toBe(0);
  });

  test('computes weighted average and excludes rejected proofs', () => {
    const result = computeWeightedRatingFromReviews(
      [
        { rating: 5, proofStatus: 'verified' },         // weight 1.5 -> score 7.5
        { rating: 4, proofStatus: 'submitted_proof' },  // weight 1.0 -> score 4.0
        { rating: 2, proofStatus: 'unconfirmed' },      // weight 0.3 -> score 0.6
        { rating: 1, proofStatus: 'rejected' },         // excluded (0)
      ],
      3.5,
      5.0,
    );

    expect(result.reviewCount).toBe(3);
    expect(result.verifiedReviewCount).toBe(1);
    expect(result.weightedVoteSum).toBe(2.8);
    expect(result.weightedScoreSum).toBe(12.1);
    expect(result.rawWeightedAverage).toBe(4.32);

    // Bayesian: (2.8 / 7.8) * (12.1 / 2.8) + (5 / 7.8) * 3.5 = (12.1 + 17.5) / 7.8 = 3.79
    expect(result.weightedRating).toBe(3.79);
  });

  test('pulls low-volume 5-star page toward global mean C', () => {
    const singleUnconfirmed = computeWeightedRatingFromReviews(
      [{ rating: 5, proofStatus: 'unconfirmed' }],
      3.5,
      5.0,
    );
    const highVolumeVerified = computeWeightedRatingFromReviews(
      Array.from({ length: 10 }, () => ({ rating: 4.5, proofStatus: 'verified' as const })),
      3.5,
      5.0,
    );

    expect(singleUnconfirmed.weightedRating).toBeLessThan(3.7);
    expect(highVolumeVerified.weightedRating).toBeGreaterThan(singleUnconfirmed.weightedRating);
  });

  test('computeBayesianScore returns fallback global mean when vote sum is zero', () => {
    expect(computeBayesianScore(0, 0, 3.8, 5)).toBe(3.8);
  });

  test('computeGlobalMeanC aggregates weighted sums across approved pages', () => {
    const meanC = computeGlobalMeanC([
      { weightedVoteSum: 10, weightedScoreSum: 40 },
      { weightedVoteSum: 5, weightedScoreSum: 25 },
      { weightedVoteSum: 0, weightedScoreSum: 0 },
    ]);
    expect(meanC).toBe(4.33);
  });

  test('computeRecommendedScore rewards likes, verified reviews, and emerging boost', () => {
    const base = computeRecommendedScore({
      weightedRating: 4.0,
      likeCount: 0,
      verifiedReviewCount: 0,
      isEmerging: false,
    });
    const boosted = computeRecommendedScore({
      weightedRating: 4.0,
      likeCount: 99,
      verifiedReviewCount: 4,
      isEmerging: true,
    });
    expect(boosted).toBeGreaterThan(base);
  });
});
