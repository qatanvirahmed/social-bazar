import { Timestamp } from 'firebase-admin/firestore';
import {
  BAYESIAN_CONFIG,
  COLLECTIONS,
  HOME_FEED_DOC_ID,
  HOME_FEED_SECTION_LIMIT,
} from '../config/constants';
import { db } from '../config/firebase';
import { HomeFeedDoc, HomeFeedItem, PageDoc } from '../types/models';
import {
  computeBayesianScore,
  computeGlobalMeanC,
  computeRecommendedScore,
} from '../utils/rating';

function toHomeFeedItem(page: PageDoc, bayesianRating: number): HomeFeedItem {
  return {
    id: page.id,
    name: page.name,
    category: page.category,
    facebookUrl: page.facebookUrl,
    normalizedFbKey: page.normalizedFbKey,
    weightedRating: bayesianRating,
    rawWeightedAverage: page.rawWeightedAverage ?? bayesianRating,
    reviewCount: page.reviewCount ?? 0,
    verifiedReviewCount: page.verifiedReviewCount ?? 0,
    likeCount: page.likeCount ?? 0,
    isSponsored: Boolean(page.isSponsored),
    isEmerging: Boolean(page.isEmerging),
    submittedByName: page.submittedByName ?? 'Community Member',
  };
}

/**
 * Rebuilds the single pre-computed `meta/home_feed` document used by Android & Web clients
 * so the home screen loads in 1 Firestore read.
 *
 * Sections:
 * - topRated: Bayesian-smoothed Weighted Rating (verified 1.5, submitted_proof 1.0, unconfirmed 0.3)
 * - mostLiked: Sorted by likeCount desc
 * - sponsored: Manual admin tick `isSponsored === true`
 * - newEmerging: Manual admin tick `isEmerging === true`
 * - recommended: Hybrid blend of Bayesian rating, likes (log10), verified reviews & emerging boost
 */
export async function recomputeHomeFeed(
  limitPerSection: number = HOME_FEED_SECTION_LIMIT,
): Promise<HomeFeedDoc> {
  const snapshot = await db
    .collection(COLLECTIONS.PAGES)
    .where('status', '==', 'approved')
    .get();

  const pages = snapshot.docs.map((doc) => ({
    ...(doc.data() as PageDoc),
    id: doc.id,
  }));

  const globalMeanC = computeGlobalMeanC(
    pages.map((p) => ({
      weightedVoteSum: p.weightedVoteSum ?? 0,
      weightedScoreSum: p.weightedScoreSum ?? 0,
    })),
    BAYESIAN_CONFIG.DEFAULT_GLOBAL_MEAN_C,
  );

  const priorWeightM = BAYESIAN_CONFIG.PRIOR_WEIGHT_M;

  const enriched = pages.map((page) => {
    const smoothedRating = computeBayesianScore(
      page.weightedVoteSum ?? 0,
      page.rawWeightedAverage ?? globalMeanC,
      globalMeanC,
      priorWeightM,
    );
    const recommendedScore = computeRecommendedScore({
      weightedRating: smoothedRating,
      likeCount: page.likeCount ?? 0,
      verifiedReviewCount: page.verifiedReviewCount ?? 0,
      isEmerging: Boolean(page.isEmerging),
    });

    return {
      page,
      item: toHomeFeedItem(page, smoothedRating),
      recommendedScore,
      createdMillis: page.createdAt?.toMillis?.() ?? 0,
    };
  });

  const topRated = [...enriched]
    .sort((a, b) => {
      if (b.item.weightedRating !== a.item.weightedRating) {
        return b.item.weightedRating - a.item.weightedRating;
      }
      return b.item.reviewCount - a.item.reviewCount;
    })
    .slice(0, limitPerSection)
    .map((e) => e.item);

  const mostLiked = [...enriched]
    .sort((a, b) => {
      if (b.item.likeCount !== a.item.likeCount) {
        return b.item.likeCount - a.item.likeCount;
      }
      return b.item.weightedRating - a.item.weightedRating;
    })
    .slice(0, limitPerSection)
    .map((e) => e.item);

  const sponsored = [...enriched]
    .filter((e) => e.item.isSponsored)
    .sort((a, b) => b.item.weightedRating - a.item.weightedRating)
    .slice(0, limitPerSection)
    .map((e) => e.item);

  const newEmerging = [...enriched]
    .filter((e) => e.item.isEmerging)
    .sort((a, b) => b.createdMillis - a.createdMillis)
    .slice(0, limitPerSection)
    .map((e) => e.item);

  const recommended = [...enriched]
    .sort((a, b) => b.recommendedScore - a.recommendedScore)
    .slice(0, limitPerSection)
    .map((e) => e.item);

  const feedDoc: HomeFeedDoc = {
    topRated,
    mostLiked,
    sponsored,
    newEmerging,
    recommended,
    globalMeanC,
    priorWeightM,
    totalApprovedPages: pages.length,
    computedAt: Timestamp.now(),
  };

  await db
    .collection(COLLECTIONS.META)
    .doc(HOME_FEED_DOC_ID)
    .set(feedDoc);

  return feedDoc;
}
