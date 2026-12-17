import { Timestamp } from 'firebase-admin/firestore';
import { HttpsError, onCall } from 'firebase-functions/v2/https';
import { COLLECTIONS, POINTS_MODEL, REGION } from '../config/constants';
import { db } from '../config/firebase';
import { applyPointsLedgerInTransaction } from '../services/pointsLedger';
import { AdRewardDailyDoc, UserDoc } from '../types/models';
import { requireAuth } from '../utils/auth';
import { getDhakaDateString } from '../utils/dateUtils';
import { evaluateRewardedAdClaim } from '../utils/gamification';

/**
 * Server-validated Daily Rewarded Ad claim.
 * Awards +5 pts/ad, strictly capped at 3 ads/day per user using `Asia/Dhaka` date string.
 * Blocks the 4th+ attempt with `resource-exhausted`.
 */
export const claimDailyRewardedAd = onCall(
  { region: REGION, minInstances: 0 },
  async (request) => {
    const auth = requireAuth(request);
    const adUnitId =
      typeof request.data?.adUnitId === 'string' && request.data.adUnitId.trim()
        ? request.data.adUnitId.trim()
        : 'rewarded_default';

    const now = new Date();
    const nowTs = Timestamp.fromDate(now);
    const dhakaDate = getDhakaDateString(now);

    const adDailyRef = db.collection(COLLECTIONS.AD_REWARDS).doc(`${auth.uid}_${dhakaDate}`);

    const result = await db.runTransaction(async (tx) => {
      const snap = await tx.get(adDailyRef);
      const existing = snap.exists ? (snap.data() as AdRewardDailyDoc) : null;
      const existingCount = existing?.count ?? 0;

      const decision = evaluateRewardedAdClaim(existingCount, dhakaDate);
      if (!decision.allowed) {
        throw new HttpsError('resource-exhausted', decision.reason ?? 'Daily ad cap reached.');
      }

      const updatedDoc: AdRewardDailyDoc = {
        userId: auth.uid,
        dhakaDate,
        count: decision.newCount,
        lastClaimedAt: nowTs,
        adUnitIds: [...(existing?.adUnitIds ?? []), adUnitId],
      };
      tx.set(adDailyRef, updatedDoc);

      const ledgerResult = await applyPointsLedgerInTransaction(tx, {
        userId: auth.uid,
        delta: decision.pointsToAward,
        reason: 'rewarded_ad',
        referenceId: `${dhakaDate}#${decision.newCount}`,
        referenceType: 'ad',
        userDisplayName: auth.name,
        userEmail: auth.email,
        note: `Rewarded ad ${decision.newCount}/${POINTS_MODEL.REWARDED_AD_DAILY_CAP} (${dhakaDate} Asia/Dhaka)`,
        now,
      });

      return {
        dhakaDate,
        adsClaimedToday: decision.newCount,
        adsRemainingToday: POINTS_MODEL.REWARDED_AD_DAILY_CAP - decision.newCount,
        pointsAwarded: decision.pointsToAward,
        pointsBalance: ledgerResult.newBalance,
        level: ledgerResult.level,
        badges: ledgerResult.badges,
      };
    });

    return result;
  },
);

/**
 * Returns the authenticated user's points balance, level, badges, and daily ad status.
 */
export const getUserPointsSummary = onCall(
  { region: REGION, minInstances: 0 },
  async (request) => {
    const auth = requireAuth(request);
    const dhakaDate = getDhakaDateString();

    const [userSnap, adSnap] = await Promise.all([
      db.collection(COLLECTIONS.USERS).doc(auth.uid).get(),
      db.collection(COLLECTIONS.AD_REWARDS).doc(`${auth.uid}_${dhakaDate}`).get(),
    ]);

    const user = userSnap.exists ? (userSnap.data() as UserDoc) : null;
    const adsClaimedToday = adSnap.exists ? ((adSnap.data() as AdRewardDailyDoc).count ?? 0) : 0;

    return {
      pointsBalance: user?.pointsBalance ?? 0,
      lifetimePoints: user?.lifetimePoints ?? 0,
      level: user?.level ?? 1,
      levelLabel: user?.levelLabel ?? 'L1',
      badges: user?.badges ?? [],
      approvedPagesCount: user?.approvedPagesCount ?? 0,
      verifiedReviewsCount: user?.verifiedReviewsCount ?? 0,
      rejectedProofsCount: user?.rejectedProofsCount ?? 0,
      dhakaDate,
      adsClaimedToday,
      adsRemainingToday: Math.max(0, POINTS_MODEL.REWARDED_AD_DAILY_CAP - adsClaimedToday),
    };
  },
);
