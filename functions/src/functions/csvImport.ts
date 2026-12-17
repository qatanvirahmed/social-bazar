import { Timestamp } from 'firebase-admin/firestore';
import { HttpsError, onCall } from 'firebase-functions/v2/https';
import { COLLECTIONS, CSV_BATCH_SIZE, REGION } from '../config/constants';
import { db } from '../config/firebase';
import { PageDoc, PageSlugDoc } from '../types/models';
import { requireAdmin } from '../utils/auth';
import { chunkArray, parsePagesCsv } from '../utils/csvParser';
import { assertNonEmptyString } from '../utils/errors';

/**
 * Checks existing `page_slugs/{normalizedFbKey}` records in batches and returns a
 * full preview (valid, invalid, duplicate in CSV, duplicate in Firestore).
 */
export const previewCsvPagesImport = onCall(
  { region: REGION, minInstances: 0 },
  async (request) => {
    requireAdmin(request);
    const csvContent = assertNonEmptyString(request.data?.csvContent, 'csvContent');

    let parsedRows;
    try {
      parsedRows = parsePagesCsv(csvContent);
    } catch (err) {
      throw new HttpsError(
        'invalid-argument',
        err instanceof Error ? err.message : 'Unable to parse CSV content.',
      );
    }

    const validRows = parsedRows.filter((r) => r.status === 'valid' && r.normalizedFbKey);
    const existingKeys = new Set<string>();

    // Firestore getAll supports batching up to 100-400 refs cleanly
    for (const chunk of chunkArray(validRows, CSV_BATCH_SIZE)) {
      const refs = chunk.map((row) =>
        db.collection(COLLECTIONS.PAGE_SLUGS).doc(row.normalizedFbKey!),
      );
      const snaps = await db.getAll(...refs);
      for (const snap of snaps) {
        if (snap.exists) {
          existingKeys.add(snap.id);
        }
      }
    }

    const preview = parsedRows.map((row) => {
      if (row.status === 'valid' && row.normalizedFbKey && existingKeys.has(row.normalizedFbKey)) {
        return {
          ...row,
          status: 'duplicate_in_db' as const,
          error: `Already exists in Firestore (key: ${row.normalizedFbKey}).`,
        };
      }
      return row;
    });

    return {
      totalRows: parsedRows.length,
      validCount: preview.filter((r) => r.status === 'valid').length,
      duplicateInCsvCount: preview.filter((r) => r.status === 'duplicate_in_csv').length,
      duplicateInDbCount: preview.filter((r) => r.status === 'duplicate_in_db').length,
      invalidCount: preview.filter((r) => r.status === 'invalid').length,
      rows: preview,
    };
  },
);

/**
 * Commits valid, non-duplicate CSV rows into `pages` and `page_slugs` using
 * 400-item Firestore batches (each page writes 2 docs -> chunked by 200 pages per 400-write batch).
 * Also logs an audit record in `import_jobs/{jobId}`.
 */
export const commitCsvPagesImport = onCall(
  { region: REGION, minInstances: 0, timeoutSeconds: 300 },
  async (request) => {
    const admin = requireAdmin(request);
    const csvContent = assertNonEmptyString(request.data?.csvContent, 'csvContent');

    let parsedRows;
    try {
      parsedRows = parsePagesCsv(csvContent);
    } catch (err) {
      throw new HttpsError(
        'invalid-argument',
        err instanceof Error ? err.message : 'Unable to parse CSV content.',
      );
    }

    const validRows = parsedRows.filter((r) => r.status === 'valid' && r.data && r.normalizedFbKey);

    // Filter out keys already present in Firestore
    const existingKeys = new Set<string>();
    for (const chunk of chunkArray(validRows, CSV_BATCH_SIZE)) {
      const refs = chunk.map((row) =>
        db.collection(COLLECTIONS.PAGE_SLUGS).doc(row.normalizedFbKey!),
      );
      const snaps = await db.getAll(...refs);
      for (const snap of snaps) {
        if (snap.exists) {
          existingKeys.add(snap.id);
        }
      }
    }

    const rowsToInsert = validRows.filter((r) => !existingKeys.has(r.normalizedFbKey!));

    // Each page requires 2 Firestore writes (pages + page_slugs).
    // Chunking at CSV_BATCH_SIZE / 2 = 200 items guarantees 400 writes per batch (< 500 Firestore limit).
    const itemsPerBatch = Math.floor(CSV_BATCH_SIZE / 2);
    const now = Timestamp.now();
    let importedCount = 0;

    for (const chunk of chunkArray(rowsToInsert, itemsPerBatch)) {
      const batch = db.batch();
      for (const row of chunk) {
        const pageRef = db.collection(COLLECTIONS.PAGES).doc();
        const slugRef = db.collection(COLLECTIONS.PAGE_SLUGS).doc(row.normalizedFbKey!);
        const data = row.data!;

        const pageDoc: PageDoc = {
          id: pageRef.id,
          name: data.name,
          category: data.category,
          facebookUrl: data.facebookUrl,
          normalizedUrl: row.normalizedUrl!,
          normalizedFbKey: row.normalizedFbKey!,
          ...(data.description ? { description: data.description } : {}),
          ...(data.phone ? { phone: data.phone } : {}),
          ...(data.location ? { location: data.location } : {}),
          status: 'approved',
          submittedBy: admin.uid,
          submittedByName: 'Social Bazar Admin',
          isSponsored: data.isSponsored,
          isEmerging: data.isEmerging,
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

        const slugDoc: PageSlugDoc = {
          normalizedFbKey: row.normalizedFbKey!,
          normalizedUrl: row.normalizedUrl!,
          pageId: pageRef.id,
          submissionId: null,
          status: 'approved',
          createdAt: now,
          updatedAt: now,
        };

        batch.set(pageRef, pageDoc);
        batch.set(slugRef, slugDoc);
        importedCount += 1;
      }
      await batch.commit();
    }

    const jobRef = db.collection(COLLECTIONS.IMPORT_JOBS).doc();
    const skippedDuplicates = existingKeys.size + parsedRows.filter((r) => r.status === 'duplicate_in_csv').length;
    const invalidCount = parsedRows.filter((r) => r.status === 'invalid').length;

    await jobRef.set({
      id: jobRef.id,
      importedBy: admin.uid,
      totalRows: parsedRows.length,
      importedCount,
      skippedDuplicates,
      invalidCount,
      writeBatchLimit: CSV_BATCH_SIZE,
      createdAt: now,
    });

    return {
      jobId: jobRef.id,
      totalRows: parsedRows.length,
      importedCount,
      skippedDuplicates,
      invalidCount,
    };
  },
);
