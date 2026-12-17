import { Timestamp } from 'firebase-admin/firestore';
import { onSchedule } from 'firebase-functions/v2/scheduler';
import {
  BADGE_IDS,
  BADGE_THRESHOLDS,
  COLLECTIONS,
  CSV_BATCH_SIZE,
  DELETED_USER_ID,
  DHAKA_TIMEZONE,
  REGION,
} from '../config/constants';
import { db } from '../config/firebase';
import { LeaderboardDoc, LeaderboardEntry, PointsLedgerDoc, UserDoc } from '../types/models';
import { chunkArray } from '../utils/csvParser';
import { getPreviousDhakaMonthKey } from '../utils/dateUtils';
import { evaluateBadges } from '../utils/gamification';

/**
 * Scheduled monthly leaderboard rollup.
 * Runs at 00:30 Asia/Dhaka on the 1st of every month to aggregate the previous month's
 * `points_ledger` transactions, store Top 50 rankings in `leaderboards/{YYYY-MM}`,
 * and award the `Top Contributor` badge to the Top 10 users.
 */
export const monthlyLeaderboardRollup = onSchedule(
  {
    schedule: '30 0 1 * *',
    timeZone: DHAKA_TIMEZONE,
    region: REGION,
    minInstances: 0,
  },
  async () => {
    const monthKey = getPreviousDhakaMonthKey();
    const ledgerSnap = await db
      .collection(COLLECTIONS.POINTS_LEDGER)
      .where('monthKey', '==', monthKey)
      .get();

    const userTotals = new Map<string, number>();
    for (const doc of ledgerSnap.docs) {
      const entry = doc.data() as PointsLedgerDoc;
      if (!entry.userId || entry.userId === DELETED_USER_ID) {
        continue;
      }
      userTotals.set(entry.userId, (userTotals.get(entry.userId) ?? 0) + entry.delta);
    }

    const sortedUsers = Array.from(userTotals.entries())
      .filter(([, pts]) => pts > 0)
      .sort((a, b) => b[1] - a[1]);

    const top50 = sortedUsers.slice(0, 50);
    const userRefs = top50.map(([uid]) => db.collection(COLLECTIONS.USERS).doc(uid));
    const userSnaps = userRefs.length > 0 ? await db.getAll(...userRefs) : [];

    const userMap = new Map<string, UserDoc>();
    for (const snap of userSnaps) {
      if (snap.exists) {
        userMap.set(snap.id, snap.data() as UserDoc);
      }
    }

    const entries: LeaderboardEntry[] = top50.map(([uid, monthlyPoints], index) => {
      const user = userMap.get(uid);
      const isTop10 = index < BADGE_THRESHOLDS.TOP_CONTRIBUTOR_LEADERBOARD_RANK;
      const badges = evaluateBadges({
        verifiedReviewsCount: user?.verifiedReviewsCount ?? 0,
        rejectedProofsCount: user?.rejectedProofsCount ?? 0,
        approvedPagesCount: user?.approvedPagesCount ?? 0,
        isTop10Contributor: isTop10 || Boolean(user?.isTop10Contributor),
      });

      return {
        rank: index + 1,
        userId: uid,
        displayName: user?.displayName ?? 'Community Member',
        monthlyPoints,
        level: user?.level ?? 1,
        badges,
      };
    });

    const leaderboardDoc: LeaderboardDoc = {
      monthKey,
      entries,
      totalParticipants: sortedUsers.length,
      computedAt: Timestamp.now(),
    };

    await db.collection(COLLECTIONS.LEADERBOARDS).doc(monthKey).set(leaderboardDoc);

    // Persist Top Contributor badge for Top 10 ranked users
    const top10Entries = entries.slice(0, BADGE_THRESHOLDS.TOP_CONTRIBUTOR_LEADERBOARD_RANK);
    for (const chunk of chunkArray(top10Entries, CSV_BATCH_SIZE)) {
      const batch = db.batch();
      for (const item of chunk) {
        const userRef = db.collection(COLLECTIONS.USERS).doc(item.userId);
        const existingUser = userMap.get(item.userId);
        const updatedBadges = Array.from(
          new Set([...(existingUser?.badges ?? []), BADGE_IDS.TOP_CONTRIBUTOR]),
        );
        batch.set(
          userRef,
          {
            isTop10Contributor: true,
            badges: updatedBadges,
            updatedAt: Timestamp.now(),
          },
          { merge: true },
        );
      }
      await batch.commit();
    }
  },
);
