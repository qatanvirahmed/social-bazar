import { Timestamp } from 'firebase-admin/firestore';
import { HttpsError, onCall } from 'firebase-functions/v2/https';
import { onDocumentWritten } from 'firebase-functions/v2/firestore';
import { COLLECTIONS, POINTS_MODEL, REGION } from '../config/constants';
import { db } from '../config/firebase';
import { PageDoc, PageSlugDoc, PageSubmissionDoc } from '../types/models';
import { requireAdmin, requireAuth } from '../utils/auth';
import { assertNonEmptyString } from '../utils/errors';
import { normalizeFacebookUrl } from '../utils/urlNormalizer';
import { applyPointsLedgerInTransaction } from '../services/pointsLedger';

/**
 * O(1) duplicate Facebook page lookup using `page_slugs/{normalizedFbKey}`.
 */
export const checkPageDuplicate = onCall({ region: REGION, minInstances: 0 }, async (request) => {
  const rawUrl = assertNonEmptyString(request.data?.facebookUrl, 'facebookUrl');

  let normalized;
  try {
    normalized = normalizeFacebookUrl(rawUrl);
  } catch (err) {
    throw new HttpsError(
      'invalid-argument',
      err instanceof Error ? err.message : 'Invalid Facebook URL.',
    );
  }

  const slugSnap = await db
    .collection(COLLECTIONS.PAGE_SLUGS)
    .doc(normalized.normalizedFbKey)
    .get();

  if (!slugSnap.exists) {
    return {
      isDuplicate: false,
      normalizedUrl: normalized.normalizedUrl,
      normalizedFbKey: normalized.normalizedFbKey,
      existingStatus: null,
      existingPageId: null,
      existingSubmissionId: null,
    };
  }

  const slug = slugSnap.data() as PageSlugDoc;
  return {
    isDuplicate: true,
    normalizedUrl: normalized.normalizedUrl,
    normalizedFbKey: normalized.normalizedFbKey,
    existingStatus: slug.status,
    existingPageId: slug.pageId,
    existingSubmissionId: slug.submissionId,
  };
});

/**
 * Submits a new unique Facebook business page for admin approval.
 * Atomically reserves `page_slugs/{normalizedFbKey}` to prevent race-condition duplicates.
 */
export const submitPage = onCall({ region: REGION, minInstances: 0 }, async (request) => {
  const auth = requireAuth(request);
  const name = assertNonEmptyString(request.data?.name, 'name');
  const category = assertNonEmptyString(request.data?.category, 'category');
  const rawUrl = assertNonEmptyString(request.data?.facebookUrl, 'facebookUrl');
  const description =
    typeof request.data?.description === 'string' ? request.data.description.trim() : undefined;
  const phone = typeof request.data?.phone === 'string' ? request.data.phone.trim() : undefined;
  const location =
    typeof request.data?.location === 'string' ? request.data.location.trim() : undefined;

  let normalized;
  try {
    normalized = normalizeFacebookUrl(rawUrl);
  } catch (err) {
    throw new HttpsError(
      'invalid-argument',
      err instanceof Error ? err.message : 'Invalid Facebook URL.',
    );
  }

  const slugRef = db.collection(COLLECTIONS.PAGE_SLUGS).doc(normalized.normalizedFbKey);
  const submissionRef = db.collection(COLLECTIONS.PAGE_SUBMISSIONS).doc();

  await db.runTransaction(async (tx) => {
    const slugSnap = await tx.get(slugRef);
    if (slugSnap.exists) {
      const existing = slugSnap.data() as PageSlugDoc;
      throw new HttpsError(
        'already-exists',
        `This Facebook page is already ${existing.status === 'approved' ? 'listed' : 'pending review'}.`,
      );
    }

    const now = Timestamp.now();
    const submissionDoc: PageSubmissionDoc = {
      id: submissionRef.id,
      name,
      category,
      facebookUrl: rawUrl,
      normalizedUrl: normalized.normalizedUrl,
      normalizedFbKey: normalized.normalizedFbKey,
      ...(description ? { description } : {}),
      ...(phone ? { phone } : {}),
      ...(location ? { location } : {}),
      submittedBy: auth.uid,
      submittedByName: auth.name,
      status: 'pending',
      createdAt: now,
      updatedAt: now,
    };

    const slugDoc: PageSlugDoc = {
      normalizedFbKey: normalized.normalizedFbKey,
      normalizedUrl: normalized.normalizedUrl,
      pageId: null,
      submissionId: submissionRef.id,
      status: 'pending',
      createdAt: now,
      updatedAt: now,
    };

    tx.set(submissionRef, submissionDoc);
    tx.set(slugRef, slugDoc);
  });

  return {
    submissionId: submissionRef.id,
    normalizedUrl: normalized.normalizedUrl,
    normalizedFbKey: normalized.normalizedFbKey,
    status: 'pending',
  };
});

/**
 * Admin callable to approve or reject a page submission.
 * - On approve: creates `pages/{pageId}`, updates `page_slugs/{normalizedFbKey}`,
 *   and awards +50 points to the submitter in `points_ledger`.
 * - On reject: marks submission rejected with reason and frees `page_slugs/{normalizedFbKey}`.
 */
export const adminReviewPageSubmission = onCall(
  { region: REGION, minInstances: 0 },
  async (request) => {
    const admin = requireAdmin(request);
    const submissionId = assertNonEmptyString(request.data?.submissionId, 'submissionId');
    const decision = assertNonEmptyString(request.data?.decision, 'decision');
    const rejectionReason =
      typeof request.data?.rejectionReason === 'string'
        ? request.data.rejectionReason.trim()
        : '';
    const isSponsored = Boolean(request.data?.isSponsored);
    const isEmerging = Boolean(request.data?.isEmerging);

    if (decision !== 'approve' && decision !== 'reject') {
      throw new HttpsError('invalid-argument', 'decision must be "approve" or "reject".');
    }

    if (decision === 'reject' && !rejectionReason) {
      throw new HttpsError(
        'invalid-argument',
        'rejectionReason is required when rejecting a page submission.',
      );
    }

    const submissionRef = db.collection(COLLECTIONS.PAGE_SUBMISSIONS).doc(submissionId);

    const result = await db.runTransaction(async (tx) => {
      const subSnap = await tx.get(submissionRef);
      if (!subSnap.exists) {
        throw new HttpsError('not-found', 'Page submission not found.');
      }

      const submission = subSnap.data() as PageSubmissionDoc;
      if (submission.status !== 'pending') {
        throw new HttpsError(
          'failed-precondition',
          `Submission has already been processed (status: ${submission.status}).`,
        );
      }

      const slugRef = db.collection(COLLECTIONS.PAGE_SLUGS).doc(submission.normalizedFbKey);
      const now = Timestamp.now();

      if (decision === 'reject') {
        tx.update(submissionRef, {
          status: 'rejected',
          rejectionReason,
          reviewedBy: admin.uid,
          reviewedAt: now,
          updatedAt: now,
        });
        // Release the slug so a corrected submission can reuse it later
        tx.delete(slugRef);

        return {
          status: 'rejected' as const,
          submissionId,
          pageId: null,
          pointsAwarded: 0,
        };
      }

      const pageRef = db.collection(COLLECTIONS.PAGES).doc();
      const pageDoc: PageDoc = {
        id: pageRef.id,
        name: submission.name,
        category: submission.category,
        facebookUrl: submission.facebookUrl,
        normalizedUrl: submission.normalizedUrl,
        normalizedFbKey: submission.normalizedFbKey,
        ...(submission.description ? { description: submission.description } : {}),
        ...(submission.phone ? { phone: submission.phone } : {}),
        ...(submission.location ? { location: submission.location } : {}),
        status: 'approved',
        submittedBy: submission.submittedBy,
        submittedByName: submission.submittedByName,
        isSponsored,
        isEmerging,
        likeCount: 0,
        reviewCount: 0,
        verifiedReviewCount: 0,
        weightedVoteSum: 0,
        weightedScoreSum: 0,
        rawWeightedAverage: 0,
        weightedRating: 0,
        createdAt: now,
        updatedAt: now,
      };

      tx.set(pageRef, pageDoc);
      tx.set(
        slugRef,
        {
          normalizedFbKey: submission.normalizedFbKey,
          normalizedUrl: submission.normalizedUrl,
          pageId: pageRef.id,
          submissionId,
          status: 'approved',
          updatedAt: now,
        },
        { merge: true },
      );
      tx.update(submissionRef, {
        status: 'approved',
        approvedPageId: pageRef.id,
        reviewedBy: admin.uid,
        reviewedAt: now,
        updatedAt: now,
      });

      await applyPointsLedgerInTransaction(tx, {
        userId: submission.submittedBy,
        delta: POINTS_MODEL.PAGE_APPROVED,
        reason: 'page_approved',
        referenceId: pageRef.id,
        referenceType: 'page',
        approvedPagesDelta: 1,
        userDisplayName: submission.submittedByName,
        note: `Approved unique page: ${submission.name}`,
      });

      return {
        status: 'approved' as const,
        submissionId,
        pageId: pageRef.id,
        pointsAwarded: POINTS_MODEL.PAGE_APPROVED,
      };
    });

    return result;
  },
);

/**
 * Firestore trigger keeping `page_slugs/{normalizedFbKey}` synchronized if an admin
 * creates/deletes an approved page directly in `pages/{pageId}`.
 */
export const onPageWriteSyncSlug = onDocumentWritten(
  {
    document: `${COLLECTIONS.PAGES}/{pageId}`,
    region: REGION,
    minInstances: 0,
  },
  async (event) => {
    const before = event.data?.before.data() as PageDoc | undefined;
    const after = event.data?.after.data() as PageDoc | undefined;
    const pageId = event.params.pageId;

    // Deleted page -> remove slug if it pointed to this page
    if (!after && before?.normalizedFbKey) {
      const slugRef = db.collection(COLLECTIONS.PAGE_SLUGS).doc(before.normalizedFbKey);
      const slugSnap = await slugRef.get();
      if (slugSnap.exists && (slugSnap.data() as PageSlugDoc).pageId === pageId) {
        await slugRef.delete();
      }
      return;
    }

    // Created or updated approved page -> ensure slug points to it
    if (after?.status === 'approved' && after.normalizedFbKey) {
      const slugRef = db.collection(COLLECTIONS.PAGE_SLUGS).doc(after.normalizedFbKey);
      const now = Timestamp.now();
      await slugRef.set(
        {
          normalizedFbKey: after.normalizedFbKey,
          normalizedUrl: after.normalizedUrl,
          pageId,
          status: 'approved',
          updatedAt: now,
        },
        { merge: true },
      );
    }
  },
);
