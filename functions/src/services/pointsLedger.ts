import { FieldValue, Timestamp, Transaction } from 'firebase-admin/firestore';
import { COLLECTIONS } from '../config/constants';
import { db } from '../config/firebase';
import { PointsLedgerDoc, PointsReason, UserDoc } from '../types/models';
import { getDhakaDateString, getDhakaMonthKey } from '../utils/dateUtils';
import { calculateLevel, evaluateBadges } from '../utils/gamification';

export interface LedgerMutationInput {
  userId: string;
  delta: number;
  reason: PointsReason;
  referenceId: string;
  referenceType: PointsLedgerDoc['referenceType'];
  note?: string;
  /** Optional stat deltas applied atomically in the same transaction. */
  approvedPagesDelta?: number;
  verifiedReviewsDelta?: number;
  rejectedProofsDelta?: number;
  /** Optional explicit displayName/email used when bootstrapping a new user doc. */
  userDisplayName?: string;
  userEmail?: string | null;
  now?: Date;
}

/**
 * Atomically appends an immutable transaction to `points_ledger` and updates
 * the user's `pointsBalance`, `lifetimePoints`, `level`, and `badges`.
 *
 * Designed to be executed inside an existing Firestore Transaction so that
 * ledger records and user balances never drift out of sync.
 */
export async function applyPointsLedgerInTransaction(
  tx: Transaction,
  input: LedgerMutationInput,
): Promise<{ ledgerId: string; newBalance: number; newLifetimePoints: number; level: number; badges: string[] }> {
  const nowDate = input.now ?? new Date();
  const nowTs = Timestamp.fromDate(nowDate);
  const dhakaDate = getDhakaDateString(nowDate);
  const monthKey = getDhakaMonthKey(nowDate);

  const userRef = db.collection(COLLECTIONS.USERS).doc(input.userId);
  const userSnap = await tx.get(userRef);

  const existing = userSnap.exists ? (userSnap.data() as Partial<UserDoc>) : {};

  const prevBalance = existing.pointsBalance ?? 0;
  const prevLifetime = existing.lifetimePoints ?? 0;
  const prevApprovedPages = existing.approvedPagesCount ?? 0;
  const prevVerifiedReviews = existing.verifiedReviewsCount ?? 0;
  const prevRejectedProofs = existing.rejectedProofsCount ?? 0;
  const isTop10Contributor = existing.isTop10Contributor ?? false;

  const newBalance = Math.max(0, prevBalance + input.delta);
  // Lifetime points only grow with positive awards; penalties affect spendable balance
  // and badge eligibility (rejectedProofsCount) without erasing earned history.
  const newLifetimePoints = input.delta > 0 ? prevLifetime + input.delta : prevLifetime;

  const newApprovedPages = Math.max(0, prevApprovedPages + (input.approvedPagesDelta ?? 0));
  const newVerifiedReviews = Math.max(0, prevVerifiedReviews + (input.verifiedReviewsDelta ?? 0));
  const newRejectedProofs = Math.max(0, prevRejectedProofs + (input.rejectedProofsDelta ?? 0));

  const levelInfo = calculateLevel(newLifetimePoints);
  const badges = evaluateBadges({
    verifiedReviewsCount: newVerifiedReviews,
    rejectedProofsCount: newRejectedProofs,
    approvedPagesCount: newApprovedPages,
    isTop10Contributor,
  });

  const ledgerRef = db.collection(COLLECTIONS.POINTS_LEDGER).doc();
  const ledgerEntry: PointsLedgerDoc = {
    id: ledgerRef.id,
    userId: input.userId,
    delta: input.delta,
    reason: input.reason,
    referenceId: input.referenceId,
    referenceType: input.referenceType,
    dhakaDate,
    monthKey,
    ...(input.note ? { note: input.note } : {}),
    createdAt: nowTs,
  };

  tx.set(ledgerRef, ledgerEntry);

  if (userSnap.exists) {
    tx.update(userRef, {
      pointsBalance: newBalance,
      lifetimePoints: newLifetimePoints,
      level: levelInfo.level,
      levelLabel: levelInfo.label,
      badges,
      approvedPagesCount: newApprovedPages,
      verifiedReviewsCount: newVerifiedReviews,
      rejectedProofsCount: newRejectedProofs,
      updatedAt: FieldValue.serverTimestamp(),
    });
  } else {
    const newUser: UserDoc = {
      uid: input.userId,
      displayName: input.userDisplayName ?? 'Social Bazar User',
      email: input.userEmail ?? null,
      photoURL: null,
      pointsBalance: newBalance,
      lifetimePoints: newLifetimePoints,
      level: levelInfo.level,
      levelLabel: levelInfo.label,
      badges,
      approvedPagesCount: newApprovedPages,
      verifiedReviewsCount: newVerifiedReviews,
      rejectedProofsCount: newRejectedProofs,
      isTop10Contributor,
      isDeleted: false,
      createdAt: nowTs,
      updatedAt: nowTs,
    };
    tx.set(userRef, newUser);
  }

  return {
    ledgerId: ledgerRef.id,
    newBalance,
    newLifetimePoints,
    level: levelInfo.level,
    badges,
  };
}
