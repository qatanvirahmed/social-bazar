import { FieldValue, Timestamp } from 'firebase-admin/firestore';
import { HttpsError, onCall } from 'firebase-functions/v2/https';
import {
  BAYESIAN_CONFIG,
  COLLECTIONS,
  POINTS_MODEL,
  REGION,
} from '../config/constants';
import { db } from '../config/firebase';
import { applyPointsLedgerInTransaction } from '../services/pointsLedger';
import {
  DailyCapDoc,
  DisputeDoc,
  PageDoc,
  ProofHashDoc,
  ReviewDoc,
} from '../types/models';
import { requireAdmin, requireAuth } from '../utils/auth';
import { getDhakaDateString } from '../utils/dateUtils';
import { assertNonEmptyString, assertValidRating, assertValidSha256 } from '../utils/errors';
import { evaluateUnconfirmedReviewPoints } from '../utils/gamification';
import { computeBayesianScore, getProofWeight } from '../utils/rating';

const PROOF_PATH_REGEX = /^proofs\/\d{4}-(0[1-9]|1[0-2])\/[A-Za-z0-9_-]+\.webp$/;

/**
 * Publishes a public review IMMEDIATELY (instant publishing MVP).
 * - If proof metadata (`proofPath` + `proofSha256`) is included:
 *   - Deduplicates SHA-256 via `proof_hashes/{sha256}`
 *   - Sets `proofStatus = 'submitted_proof'`
 *   - Awards +10 pts on proof submit (remaining +15 awarded on admin approval)
 * - If no proof is included:
 *   - Sets `proofStatus = 'unconfirmed'`
 *   - Awards +5 pts up to the daily cap of 5 unconfirmed reviews/day (Asia/Dhaka)
 * - Updates the parent page's weighted rating counters inside the same transaction.
 */
export const submitReview = onCall({ region: REGION, minInstances: 0 }, async (request) => {
  const auth = requireAuth(request);
  const pageId = assertNonEmptyString(request.data?.pageId, 'pageId');
  const rating = assertValidRating(request.data?.rating);
  const comment = assertNonEmptyString(request.data?.comment, 'comment');

  const rawProofPath =
    typeof request.data?.proofPath === 'string' ? request.data.proofPath.trim() : '';
  const rawProofSha256 = request.data?.proofSha256;

  const hasProof = Boolean(rawProofPath);
  if (hasProof && !PROOF_PATH_REGEX.test(rawProofPath)) {
    throw new HttpsError(
      'invalid-argument',
      'proofPath must match proofs/{YYYY-MM}/{reviewId}.webp.',
    );
  }
  const proofSha256 = hasProof ? assertValidSha256(rawProofSha256) : null;

  const now = new Date();
  const nowTs = Timestamp.fromDate(now);
  const dhakaDate = getDhakaDateString(now);

  const pageRef = db.collection(COLLECTIONS.PAGES).doc(pageId);
  const reviewRef = db.collection(COLLECTIONS.REVIEWS).doc();
  const dailyCapRef = db.collection(COLLECTIONS.DAILY_CAPS).doc(`${auth.uid}_${dhakaDate}`);

  const result = await db.runTransaction(async (tx) => {
    const pageSnap = await tx.get(pageRef);
    if (!pageSnap.exists) {
      throw new HttpsError('not-found', 'Business page not found.');
    }
    const page = pageSnap.data() as PageDoc;
    if (page.status !== 'approved') {
      throw new HttpsError('failed-precondition', 'Cannot review a page that is not approved.');
    }

    if (proofSha256) {
      const hashRef = db.collection(COLLECTIONS.PROOF_HASHES).doc(proofSha256);
      const hashSnap = await tx.get(hashRef);
      if (hashSnap.exists) {
        throw new HttpsError(
          'already-exists',
          'This proof screenshot has already been used for another review.',
        );
      }

      const hashDoc: ProofHashDoc = {
        sha256: proofSha256,
        reviewId: reviewRef.id,
        pageId,
        uploadedBy: auth.uid,
        proofPath: rawProofPath,
        createdAt: nowTs,
      };
      tx.set(hashRef, hashDoc);
    }

    let pointsToAward = 0;
    const proofStatus: ReviewDoc['proofStatus'] = hasProof ? 'submitted_proof' : 'unconfirmed';

    if (hasProof) {
      pointsToAward = POINTS_MODEL.REVIEW_PROOF_SUBMIT; // +10 pts
    } else {
      const capSnap = await tx.get(dailyCapRef);
      const existingCap = capSnap.exists ? (capSnap.data() as DailyCapDoc) : null;
      const existingCount = existingCap?.unconfirmedReviewPointsCount ?? 0;
      pointsToAward = evaluateUnconfirmedReviewPoints(existingCount);

      if (pointsToAward > 0) {
        tx.set(
          dailyCapRef,
          {
            userId: auth.uid,
            dhakaDate,
            unconfirmedReviewPointsCount: existingCount + 1,
            updatedAt: nowTs,
          },
          { merge: true },
        );
      }
    }

    const reviewDoc: ReviewDoc = {
      id: reviewRef.id,
      pageId,
      authorId: auth.uid,
      authorName: auth.name,
      rating,
      comment,
      visibility: 'public', // Instant public publishing
      proofStatus,
      ...(hasProof ? { proofPath: rawProofPath, proofSha256: proofSha256!, proofSubmittedAt: nowTs } : {}),
      pointsAwardedForSubmission: pointsToAward,
      pointsAwardedForVerification: 0,
      disputeCount: 0,
      createdAt: nowTs,
      updatedAt: nowTs,
    };
    tx.set(reviewRef, reviewDoc);

    // Update page weighted rating incrementally
    const weight = getProofWeight(proofStatus);
    const newReviewCount = (page.reviewCount ?? 0) + 1;
    const newWeightedVoteSum = (page.weightedVoteSum ?? 0) + weight;
    const newWeightedScoreSum = (page.weightedScoreSum ?? 0) + rating * weight;
    const newRawWeightedAverage =
      newWeightedVoteSum > 0 ? newWeightedScoreSum / newWeightedVoteSum : rating;
    const newWeightedRating = computeBayesianScore(
      newWeightedVoteSum,
      newRawWeightedAverage,
      BAYESIAN_CONFIG.DEFAULT_GLOBAL_MEAN_C,
      BAYESIAN_CONFIG.PRIOR_WEIGHT_M,
    );

    tx.update(pageRef, {
      reviewCount: newReviewCount,
      weightedVoteSum: Math.round(newWeightedVoteSum * 100) / 100,
      weightedScoreSum: Math.round(newWeightedScoreSum * 100) / 100,
      rawWeightedAverage: Math.round(newRawWeightedAverage * 100) / 100,
      weightedRating: newWeightedRating,
      updatedAt: nowTs,
    });

    if (pointsToAward > 0) {
      await applyPointsLedgerInTransaction(tx, {
        userId: auth.uid,
        delta: pointsToAward,
        reason: hasProof ? 'review_proof_submitted' : 'review_unconfirmed',
        referenceId: reviewRef.id,
        referenceType: 'review',
        userDisplayName: auth.name,
        userEmail: auth.email,
        note: hasProof ? 'Review proof submitted (+10 pts)' : 'Unconfirmed review (+5 pts)',
        now,
      });
    }

    return {
      reviewId: reviewRef.id,
      proofStatus,
      visibility: 'public',
      pointsAwarded: pointsToAward,
      pageWeightedRating: newWeightedRating,
    };
  });

  return result;
});

/**
 * Adds a proof screenshot to an existing unconfirmed review, enforcing SHA-256 deduplication.
 */
export const submitReviewProof = onCall({ region: REGION, minInstances: 0 }, async (request) => {
  const auth = requireAuth(request);
  const reviewId = assertNonEmptyString(request.data?.reviewId, 'reviewId');
  const proofPath = assertNonEmptyString(request.data?.proofPath, 'proofPath');
  const proofSha256 = assertValidSha256(request.data?.proofSha256);

  if (!PROOF_PATH_REGEX.test(proofPath)) {
    throw new HttpsError('invalid-argument', 'proofPath must match proofs/{YYYY-MM}/{reviewId}.webp.');
  }

  const now = new Date();
  const nowTs = Timestamp.fromDate(now);
  const reviewRef = db.collection(COLLECTIONS.REVIEWS).doc(reviewId);
  const hashRef = db.collection(COLLECTIONS.PROOF_HASHES).doc(proofSha256);

  return db.runTransaction(async (tx) => {
    const [reviewSnap, hashSnap] = await Promise.all([tx.get(reviewRef), tx.get(hashRef)]);
    if (!reviewSnap.exists) {
      throw new HttpsError('not-found', 'Review not found.');
    }
    const review = reviewSnap.data() as ReviewDoc;
    if (review.authorId !== auth.uid) {
      throw new HttpsError('permission-denied', 'You can only attach proof to your own review.');
    }
    if (review.proofStatus !== 'unconfirmed') {
      throw new HttpsError(
        'failed-precondition',
        `Proof cannot be added when status is "${review.proofStatus}".`,
      );
    }
    if (hashSnap.exists) {
      throw new HttpsError('already-exists', 'Duplicate proof image hash detected.');
    }

    const pageRef = db.collection(COLLECTIONS.PAGES).doc(review.pageId);
    const pageSnap = await tx.get(pageRef);
    const page = pageSnap.data() as PageDoc | undefined;

    const hashDoc: ProofHashDoc = {
      sha256: proofSha256,
      reviewId,
      pageId: review.pageId,
      uploadedBy: auth.uid,
      proofPath,
      createdAt: nowTs,
    };
    tx.set(hashRef, hashDoc);

    tx.update(reviewRef, {
      proofStatus: 'submitted_proof',
      proofPath,
      proofSha256,
      proofSubmittedAt: nowTs,
      updatedAt: nowTs,
    });

    if (page) {
      const oldW = getProofWeight('unconfirmed');
      const newW = getProofWeight('submitted_proof');
      const deltaW = newW - oldW;
      const newVoteSum = Math.max(0, (page.weightedVoteSum ?? 0) + deltaW);
      const newScoreSum = Math.max(0, (page.weightedScoreSum ?? 0) + review.rating * deltaW);
      const newRawAvg = newVoteSum > 0 ? newScoreSum / newVoteSum : review.rating;
      const newWeighted = computeBayesianScore(newVoteSum, newRawAvg);

      tx.update(pageRef, {
        weightedVoteSum: Math.round(newVoteSum * 100) / 100,
        weightedScoreSum: Math.round(newScoreSum * 100) / 100,
        rawWeightedAverage: Math.round(newRawAvg * 100) / 100,
        weightedRating: newWeighted,
        updatedAt: nowTs,
      });
    }

    // Upgrade user reward from unconfirmed (+5) to proof submit (+10) by awarding the difference (+5)
    const upgradeDelta = Math.max(
      0,
      POINTS_MODEL.REVIEW_PROOF_SUBMIT - (review.pointsAwardedForSubmission ?? 0),
    );
    if (upgradeDelta > 0) {
      await applyPointsLedgerInTransaction(tx, {
        userId: auth.uid,
        delta: upgradeDelta,
        reason: 'review_proof_submitted',
        referenceId: reviewId,
        referenceType: 'review',
        userDisplayName: auth.name,
        userEmail: auth.email,
        note: 'Proof attached to existing review',
        now,
      });
      tx.update(reviewRef, {
        pointsAwardedForSubmission: (review.pointsAwardedForSubmission ?? 0) + upgradeDelta,
      });
    }

    return {
      reviewId,
      proofStatus: 'submitted_proof',
      pointsAwarded: upgradeDelta,
    };
  });
});

/**
 * Queues a dispute/report against a public review for Admin moderation.
 */
export const reportReview = onCall({ region: REGION, minInstances: 0 }, async (request) => {
  const auth = requireAuth(request);
  const reviewId = assertNonEmptyString(request.data?.reviewId, 'reviewId');
  const reason = assertNonEmptyString(request.data?.reason, 'reason');
  const details =
    typeof request.data?.details === 'string' ? request.data.details.trim() : undefined;

  const reviewRef = db.collection(COLLECTIONS.REVIEWS).doc(reviewId);
  const disputeRef = db.collection(COLLECTIONS.DISPUTES).doc();

  await db.runTransaction(async (tx) => {
    const reviewSnap = await tx.get(reviewRef);
    if (!reviewSnap.exists) {
      throw new HttpsError('not-found', 'Review not found.');
    }
    const review = reviewSnap.data() as ReviewDoc;

    const disputeDoc: DisputeDoc = {
      id: disputeRef.id,
      reviewId,
      pageId: review.pageId,
      reportedBy: auth.uid,
      reason,
      ...(details ? { details } : {}),
      status: 'open',
      createdAt: Timestamp.now(),
    };

    tx.set(disputeRef, disputeDoc);
    tx.update(reviewRef, {
      disputeCount: FieldValue.increment(1),
      updatedAt: Timestamp.now(),
    });
  });

  return {
    disputeId: disputeRef.id,
    status: 'open',
  };
});

/**
 * Admin callable to approve or reject a submitted review proof.
 * - Approve: upgrades weight from 1.0 -> 1.5, awards +15 pts (total verified = 25 pts), increments verifiedReviewsCount.
 * - Reject: requires rejectionReason, drops weight from 1.0 -> 0, deducts -10 pts, increments rejectedProofsCount.
 */
export const adminReviewProof = onCall({ region: REGION, minInstances: 0 }, async (request) => {
  const admin = requireAdmin(request);
  const reviewId = assertNonEmptyString(request.data?.reviewId, 'reviewId');
  const decision = assertNonEmptyString(request.data?.decision, 'decision');
  const rejectionReason =
    typeof request.data?.rejectionReason === 'string'
      ? request.data.rejectionReason.trim()
      : '';

  if (decision !== 'approve' && decision !== 'reject') {
    throw new HttpsError('invalid-argument', 'decision must be "approve" or "reject".');
  }
  if (decision === 'reject' && !rejectionReason) {
    throw new HttpsError(
      'invalid-argument',
      'rejectionReason is required when rejecting a proof.',
    );
  }

  const now = new Date();
  const nowTs = Timestamp.fromDate(now);
  const reviewRef = db.collection(COLLECTIONS.REVIEWS).doc(reviewId);

  return db.runTransaction(async (tx) => {
    const reviewSnap = await tx.get(reviewRef);
    if (!reviewSnap.exists) {
      throw new HttpsError('not-found', 'Review not found.');
    }
    const review = reviewSnap.data() as ReviewDoc;
    if (review.proofStatus !== 'submitted_proof') {
      throw new HttpsError(
        'failed-precondition',
        `Review proof cannot be reviewed when status is "${review.proofStatus}".`,
      );
    }

    const pageRef = db.collection(COLLECTIONS.PAGES).doc(review.pageId);
    const pageSnap = await tx.get(pageRef);
    const page = pageSnap.data() as PageDoc | undefined;

    if (decision === 'approve') {
      tx.update(reviewRef, {
        proofStatus: 'verified',
        proofReviewedBy: admin.uid,
        proofReviewedAt: nowTs,
        pointsAwardedForVerification: POINTS_MODEL.REVIEW_PROOF_APPROVED_BONUS,
        updatedAt: nowTs,
      });

      if (page) {
        const deltaW = getProofWeight('verified') - getProofWeight('submitted_proof'); // +0.5
        const newVoteSum = Math.max(0, (page.weightedVoteSum ?? 0) + deltaW);
        const newScoreSum = Math.max(0, (page.weightedScoreSum ?? 0) + review.rating * deltaW);
        const newRawAvg = newVoteSum > 0 ? newScoreSum / newVoteSum : review.rating;
        const newWeighted = computeBayesianScore(newVoteSum, newRawAvg);

        tx.update(pageRef, {
          verifiedReviewCount: (page.verifiedReviewCount ?? 0) + 1,
          weightedVoteSum: Math.round(newVoteSum * 100) / 100,
          weightedScoreSum: Math.round(newScoreSum * 100) / 100,
          rawWeightedAverage: Math.round(newRawAvg * 100) / 100,
          weightedRating: newWeighted,
          updatedAt: nowTs,
        });
      }

      if (review.authorId && review.authorId !== 'deleted_user') {
        await applyPointsLedgerInTransaction(tx, {
          userId: review.authorId,
          delta: POINTS_MODEL.REVIEW_PROOF_APPROVED_BONUS, // +15 pts
          reason: 'review_proof_approved',
          referenceId: reviewId,
          referenceType: 'review',
          verifiedReviewsDelta: 1,
          note: 'Proof verified by admin (+15 pts bonus)',
          now,
        });
      }

      return {
        reviewId,
        proofStatus: 'verified',
        pointsDelta: POINTS_MODEL.REVIEW_PROOF_APPROVED_BONUS,
      };
    }

    // Reject fake/invalid proof
    tx.update(reviewRef, {
      proofStatus: 'rejected',
      proofRejectionReason: rejectionReason,
      proofReviewedBy: admin.uid,
      proofReviewedAt: nowTs,
      updatedAt: nowTs,
    });

    if (page) {
      const oldW = getProofWeight('submitted_proof'); // 1.0
      const newVoteSum = Math.max(0, (page.weightedVoteSum ?? 0) - oldW);
      const newScoreSum = Math.max(0, (page.weightedScoreSum ?? 0) - review.rating * oldW);
      const newRawAvg = newVoteSum > 0 ? newScoreSum / newVoteSum : 0;
      const newWeighted = computeBayesianScore(newVoteSum, newRawAvg);

      tx.update(pageRef, {
        weightedVoteSum: Math.round(newVoteSum * 100) / 100,
        weightedScoreSum: Math.round(newScoreSum * 100) / 100,
        rawWeightedAverage: Math.round(newRawAvg * 100) / 100,
        weightedRating: newWeighted,
        updatedAt: nowTs,
      });
    }

    if (review.authorId && review.authorId !== 'deleted_user') {
      await applyPointsLedgerInTransaction(tx, {
        userId: review.authorId,
        delta: POINTS_MODEL.REVIEW_PROOF_REJECTED_DEDUCTION, // -10 pts
        reason: 'review_proof_rejected',
        referenceId: reviewId,
        referenceType: 'review',
        rejectedProofsDelta: 1,
        note: `Proof rejected: ${rejectionReason}`,
        now,
      });
    }

    return {
      reviewId,
      proofStatus: 'rejected',
      rejectionReason,
      pointsDelta: POINTS_MODEL.REVIEW_PROOF_REJECTED_DEDUCTION,
    };
  });
});
