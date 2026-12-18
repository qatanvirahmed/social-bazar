import {
  Firestore,
  Timestamp,
  deleteDoc,
  doc,
  setDoc,
  serverTimestamp,
} from "firebase/firestore";
import { AdSlotConfig, PageRecord } from "@/lib/types";

const BAYESIAN_GLOBAL_MEAN = 3.5; // C
const BAYESIAN_MIN_REVIEWS = 5; // m
const FEED_SECTION_LIMIT = 15;

export function computeBayesianScore(page: PageRecord): number {
  const totalReviews =
    (page.verifiedReviewCount || 0) + (page.unconfirmedReviewCount || 0);
  if (totalReviews <= 0) return 0;

  // Weighted raw rating: verified reviews count 1.5x, unconfirmed 1.0x.
  const effectiveRating = page.weightedRating > 0 ? page.weightedRating : BAYESIAN_GLOBAL_MEAN;
  const weightedCount =
    (page.verifiedReviewCount || 0) * 1.5 + (page.unconfirmedReviewCount || 0) * 1.0;

  const smoothed =
    (weightedCount / (weightedCount + BAYESIAN_MIN_REVIEWS)) * effectiveRating +
    (BAYESIAN_MIN_REVIEWS / (weightedCount + BAYESIAN_MIN_REVIEWS)) * BAYESIAN_GLOBAL_MEAN;

  return Number(smoothed.toFixed(2));
}

/**
 * Serializes a PageRecord into a unified Firestore document compatible with both
 * the Web Admin console and the Android `ShopPage` Kotlin data class.
 */
export function toFirestorePageDoc(page: PageRecord): Record<string, unknown> {
  const reviewCount =
    (page.verifiedReviewCount || 0) + (page.unconfirmedReviewCount || 0);
  return {
    id: page.id,
    name: page.name,
    facebookUrl: page.facebookUrl,
    normalizedUrl: page.normalizedUrl || page.facebookUrl,
    normalizedFbKey: page.slug.toLowerCase(),
    slug: page.slug.toLowerCase(),
    categoryId: page.categoryId,
    categoryName: page.categoryName,
    category: page.categoryName,
    subCategoryId: page.subCategoryId,
    subCategoryName: page.subCategoryName,
    subCategory: page.subCategoryName,
    tags: page.tags ?? [],
    coverImageUrl: "",
    location: "",
    phone: "",
    whatsapp: "",
    description: "",
    weightedRating: Number((page.weightedRating || 0).toFixed(2)),
    verifiedReviewCount: page.verifiedReviewCount || 0,
    unconfirmedReviewCount: page.unconfirmedReviewCount || 0,
    reviewCount,
    likesCount: 0,
    isSponsored: Boolean(page.isSponsored),
    isNewEmerging: Boolean(page.isNewEmerging),
    // Android `PagesPagingSource` queries `status == "approved"`
    status: page.status === "suspended" ? "suspended" : "approved",
    adminStatus: page.status,
    createdAt: Timestamp.now(),
    createdAtIso: page.createdAt || new Date().toISOString().slice(0, 10),
    createdByLabel: page.createdByLabel || "Admin",
    updatedAt: serverTimestamp(),
  };
}

/**
 * Maps a PageRecord to the lightweight card shape stored inside `meta/home_feed`
 * and parsed directly by Android's `HomeFeed` model.
 */
function toFeedCard(page: PageRecord): Record<string, unknown> {
  const reviewCount =
    (page.verifiedReviewCount || 0) + (page.unconfirmedReviewCount || 0);
  return {
    id: page.id,
    name: page.name,
    normalizedFbKey: page.slug.toLowerCase(),
    facebookUrl: page.facebookUrl,
    category: page.categoryName,
    subCategory: page.subCategoryName,
    tags: page.tags ?? [],
    coverImageUrl: "",
    location: "",
    phone: "",
    whatsapp: "",
    description: "",
    weightedRating: Number((page.weightedRating || 0).toFixed(2)),
    reviewCount,
    likesCount: 0,
    isSponsored: Boolean(page.isSponsored),
    createdAt: Timestamp.now(),
  };
}

/**
 * Spark-plan client-side replacement for the Cloud Functions `meta/home_feed` trigger.
 * Recomputes Top Rated (Bayesian smoothed), Most Liked, Sponsored, New Emerging,
 * and Recommended arrays whenever an Admin mutates pages.
 */
export async function syncHomeFeed(
  db: Firestore,
  allPages: PageRecord[]
): Promise<void> {
  const active = allPages.filter((p) => p.status !== "suspended");

  const topRated = [...active]
    .sort((a, b) => computeBayesianScore(b) - computeBayesianScore(a))
    .slice(0, FEED_SECTION_LIMIT)
    .map(toFeedCard);

  const mostLiked = [...active]
    .sort(
      (a, b) =>
        b.verifiedReviewCount +
        b.unconfirmedReviewCount -
        (a.verifiedReviewCount + a.unconfirmedReviewCount)
    )
    .slice(0, FEED_SECTION_LIMIT)
    .map(toFeedCard);

  const sponsored = active
    .filter((p) => p.isSponsored)
    .slice(0, FEED_SECTION_LIMIT)
    .map(toFeedCard);

  const newEmerging = active
    .filter((p) => p.isNewEmerging)
    .slice(0, FEED_SECTION_LIMIT)
    .map(toFeedCard);

  const recommended = [...active]
    .sort((a, b) => {
      const scoreDiff = computeBayesianScore(b) - computeBayesianScore(a);
      if (Math.abs(scoreDiff) > 0.01) return scoreDiff;
      return (b.createdAt || "").localeCompare(a.createdAt || "");
    })
    .slice(0, FEED_SECTION_LIMIT)
    .map(toFeedCard);

  await setDoc(doc(db, "meta", "home_feed"), {
    topRated,
    mostLiked,
    sponsored,
    newEmerging,
    recommended,
    totalActivePages: active.length,
    updatedAt: serverTimestamp(),
  });
}

export async function syncPageSlug(
  db: Firestore,
  slug: string,
  pageId: string,
  normalizedUrl: string
): Promise<void> {
  const cleanSlug = slug.trim().toLowerCase();
  if (!cleanSlug) return;
  await setDoc(doc(db, "page_slugs", cleanSlug), {
    pageId,
    slug: cleanSlug,
    normalizedUrl,
    updatedAt: serverTimestamp(),
  });
}

export async function removePageSlug(db: Firestore, slug: string): Promise<void> {
  const cleanSlug = slug.trim().toLowerCase();
  if (!cleanSlug) return;
  await deleteDoc(doc(db, "page_slugs", cleanSlug));
}

export async function syncAdConfig(
  db: Firestore,
  adSlots: AdSlotConfig[]
): Promise<void> {
  await setDoc(doc(db, "meta", "ad_config"), {
    slots: adSlots,
    updatedAt: serverTimestamp(),
  });
}
