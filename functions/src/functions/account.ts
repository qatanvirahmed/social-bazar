import { Timestamp } from 'firebase-admin/firestore';
import { HttpsError, onCall } from 'firebase-functions/v2/https';
import {
  COLLECTIONS,
  CSV_BATCH_SIZE,
  DELETED_USER_DISPLAY_NAME,
  DELETED_USER_ID,
  REGION,
} from '../config/constants';
import { adminAuth, db } from '../config/firebase';
import { requireAdmin, requireAuth } from '../utils/auth';
import { chunkArray } from '../utils/csvParser';
import { assertNonEmptyString } from '../utils/errors';

/**
 * Google Play Store compliant Account Deletion callable.
 * - Anonymizes all approved `pages` and `reviews` owned by the user to `Deleted User`
 *   so community integrity and ratings stay intact.
 * - Removes PII (`email`, `displayName`, `photoURL`) from `users/{uid}` and marks `isDeleted: true`.
 * - Deletes the Firebase Auth user account last.
 */
export const deleteMyAccount = onCall({ region: REGION, minInstances: 0 }, async (request) => {
  const auth = requireAuth(request);
  const uid = auth.uid;
  const now = Timestamp.now();

  // 1. Anonymize approved pages submitted by this user
  const pagesSnap = await db.collection(COLLECTIONS.PAGES).where('submittedBy', '==', uid).get();
  for (const chunk of chunkArray(pagesSnap.docs, CSV_BATCH_SIZE)) {
    const batch = db.batch();
    for (const doc of chunk) {
      batch.update(doc.ref, {
        submittedBy: DELETED_USER_ID,
        submittedByName: DELETED_USER_DISPLAY_NAME,
        updatedAt: now,
      });
    }
    await batch.commit();
  }

  // 2. Anonymize public reviews written by this user
  const reviewsSnap = await db.collection(COLLECTIONS.REVIEWS).where('authorId', '==', uid).get();
  for (const chunk of chunkArray(reviewsSnap.docs, CSV_BATCH_SIZE)) {
    const batch = db.batch();
    for (const doc of chunk) {
      batch.update(doc.ref, {
        authorId: DELETED_USER_ID,
        authorName: DELETED_USER_DISPLAY_NAME,
        updatedAt: now,
      });
    }
    await batch.commit();
  }

  // 3. Scrub PII from users/{uid} (keep anonymized ledger integrity)
  const userRef = db.collection(COLLECTIONS.USERS).doc(uid);
  await userRef.set(
    {
      uid,
      displayName: DELETED_USER_DISPLAY_NAME,
      email: null,
      photoURL: null,
      isDeleted: true,
      deletedAt: now,
      updatedAt: now,
    },
    { merge: true },
  );

  // 4. Delete Firebase Auth identity
  try {
    await adminAuth.deleteUser(uid);
  } catch (err) {
    // Log but do not fail if already deleted in Auth
    console.warn(`deleteUser warning for ${uid}:`, err);
  }

  return {
    deleted: true,
    anonymizedPagesCount: pagesSnap.size,
    anonymizedReviewsCount: reviewsSnap.size,
  };
});

/**
 * Admin callable to permanently purge specific `Deleted User` pages or reviews
 * (e.g. spam or takedown compliance requests).
 */
export const adminPurgeDeletedUserContent = onCall(
  { region: REGION, minInstances: 0 },
  async (request) => {
    requireAdmin(request);
    const targetType = assertNonEmptyString(request.data?.targetType, 'targetType');
    const targetId = assertNonEmptyString(request.data?.targetId, 'targetId');

    if (targetType !== 'page' && targetType !== 'review') {
      throw new HttpsError('invalid-argument', 'targetType must be "page" or "review".');
    }

    if (targetType === 'page') {
      const pageRef = db.collection(COLLECTIONS.PAGES).doc(targetId);
      const snap = await pageRef.get();
      if (!snap.exists) {
        throw new HttpsError('not-found', 'Page not found.');
      }
      const data = snap.data();
      if (data?.submittedBy !== DELETED_USER_ID) {
        throw new HttpsError(
          'failed-precondition',
          'Only content owned by Deleted User can be permanently purged with this endpoint.',
        );
      }

      const batch = db.batch();
      batch.delete(pageRef);
      if (typeof data.normalizedFbKey === 'string' && data.normalizedFbKey) {
        batch.delete(db.collection(COLLECTIONS.PAGE_SLUGS).doc(data.normalizedFbKey));
      }
      await batch.commit();

      return { purged: true, targetType: 'page', targetId };
    }

    const reviewRef = db.collection(COLLECTIONS.REVIEWS).doc(targetId);
    const snap = await reviewRef.get();
    if (!snap.exists) {
      throw new HttpsError('not-found', 'Review not found.');
    }
    const data = snap.data();
    if (data?.authorId !== DELETED_USER_ID) {
      throw new HttpsError(
        'failed-precondition',
        'Only reviews owned by Deleted User can be permanently purged with this endpoint.',
      );
    }

    await reviewRef.delete();
    return { purged: true, targetType: 'review', targetId };
  },
);
