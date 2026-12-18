"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  ReactNode,
} from "react";
import {
  Timestamp,
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  serverTimestamp,
  setDoc,
  updateDoc,
  writeBatch,
} from "firebase/firestore";
import {
  AdSlotConfig,
  AdSlotKey,
  AppUser,
  CategoryNode,
  CsvImportRow,
  DisputeReport,
  PageRecord,
  PageSubmission,
  ReviewRecord,
} from "@/lib/types";
import {
  INITIAL_AD_SLOTS,
  INITIAL_CATEGORIES,
  INITIAL_DISPUTES,
  INITIAL_PAGES,
  INITIAL_REVIEWS,
  INITIAL_SUBMISSIONS,
  INITIAL_USERS,
} from "@/lib/mock-data";
import { getFirebaseClient, isFirebaseConfigured } from "@/lib/firebase";
import {
  removePageSlug,
  syncAdConfig,
  syncHomeFeed,
  syncPageSlug,
  toFirestorePageDoc,
} from "@/lib/homeFeedSync";

export type StoreSyncStatus = "demo" | "loading" | "live" | "error";

interface AdminStoreContextValue {
  categories: CategoryNode[];
  pages: PageRecord[];
  reviews: ReviewRecord[];
  submissions: PageSubmission[];
  disputes: DisputeReport[];
  adSlots: AdSlotConfig[];
  users: AppUser[];
  existingSlugs: Set<string>;
  syncStatus: StoreSyncStatus;
  syncError: string | null;
  refreshFromFirestore: () => Promise<void>;
  addCategory: (name: string) => void;
  addSubCategory: (categoryId: string, name: string) => void;
  addTag: (categoryId: string, subCategoryId: string, tag: string) => void;
  removeTag: (categoryId: string, subCategoryId: string, tag: string) => void;
  upsertPage: (page: PageRecord) => void;
  deletePage: (pageId: string) => void;
  togglePageFlag: (pageId: string, flag: "isSponsored" | "isNewEmerging") => void;
  importBulkPages: (rows: CsvImportRow[]) => number;
  approveProofReview: (reviewId: string) => void;
  rejectProofReview: (reviewId: string, reason: string) => void;
  approveSubmission: (submissionId: string) => void;
  rejectSubmission: (submissionId: string, reason: string) => void;
  resolveDispute: (disputeId: string, status: "resolved" | "dismissed", note: string) => void;
  toggleAdSlot: (key: AdSlotKey) => void;
  purgeDeletedUserContent: (uid: string) => void;
}

const AdminStoreContext = createContext<AdminStoreContextValue | null>(null);

function formatDateValue(raw: unknown): string {
  if (raw instanceof Timestamp) {
    return raw.toDate().toISOString().slice(0, 10);
  }
  if (typeof raw === "string" && raw.trim().length > 0) {
    return raw.slice(0, 10);
  }
  return new Date().toISOString().slice(0, 10);
}

function mapDocToPage(id: string, d: Record<string, unknown>): PageRecord {
  const statusRaw = String(d.adminStatus ?? d.status ?? "active").toLowerCase();
  const status: "active" | "suspended" = statusRaw === "suspended" ? "suspended" : "active";
  return {
    id,
    name: String(d.name ?? ""),
    facebookUrl: String(d.facebookUrl ?? d.normalizedUrl ?? ""),
    normalizedUrl: String(d.normalizedUrl ?? d.facebookUrl ?? ""),
    slug: String(d.slug ?? d.normalizedFbKey ?? id).toLowerCase(),
    categoryId: String(d.categoryId ?? "cat_custom"),
    categoryName: String(d.categoryName ?? d.category ?? ""),
    subCategoryId: String(d.subCategoryId ?? "sub_custom"),
    subCategoryName: String(d.subCategoryName ?? d.subCategory ?? ""),
    tags: Array.isArray(d.tags) ? d.tags.map(String) : [],
    weightedRating: Number(d.weightedRating ?? 0),
    verifiedReviewCount: Number(d.verifiedReviewCount ?? 0),
    unconfirmedReviewCount: Number(d.unconfirmedReviewCount ?? d.reviewCount ?? 0),
    isSponsored: Boolean(d.isSponsored),
    isNewEmerging: Boolean(d.isNewEmerging),
    status,
    createdAt: formatDateValue(d.createdAtIso ?? d.createdAt),
    createdByLabel: String(d.createdByLabel ?? "Admin"),
  };
}

function mapDocToReview(id: string, d: Record<string, unknown>): ReviewRecord {
  const rawStatus = String(d.status ?? d.verificationStatus ?? "pending").toLowerCase();
  let status: "pending" | "approved" | "rejected" = "pending";
  if (rawStatus === "approved" || rawStatus === "verified") status = "approved";
  else if (rawStatus === "rejected") status = "rejected";

  return {
    id,
    pageId: String(d.pageId ?? ""),
    pageName: String(d.pageName ?? d.pageId ?? ""),
    authorUid: String(d.authorUid ?? d.userId ?? ""),
    authorLabel: String(d.authorLabel ?? d.userName ?? "Member"),
    isDeletedUser: Boolean(d.isDeletedUser),
    rating: Number(d.rating ?? 5),
    comment: String(d.comment ?? ""),
    proofPath: String(d.proofPath ?? d.proofStoragePath ?? ""),
    proofSizeKb: Number(d.proofSizeKb ?? 0),
    proofHash: String(d.proofHash ?? d.proofSha256 ?? ""),
    exifStripped: d.exifStripped !== false,
    expiresAt: formatDateValue(d.expiresAt),
    status,
    rejectionReason: d.rejectionReason ? String(d.rejectionReason) : undefined,
    createdAt: formatDateValue(d.createdAt),
  };
}

function mapDocToSubmission(id: string, d: Record<string, unknown>): PageSubmission {
  const rawStatus = String(d.status ?? "pending").toLowerCase();
  const status: "pending" | "approved" | "rejected" =
    rawStatus === "approved" || rawStatus === "rejected" ? rawStatus : "pending";
  return {
    id,
    pageName: String(d.pageName ?? ""),
    facebookUrl: String(d.facebookUrl ?? d.normalizedUrl ?? ""),
    normalizedUrl: String(d.normalizedUrl ?? d.facebookUrl ?? ""),
    slug: String(d.slug ?? d.normalizedFbKey ?? "").toLowerCase(),
    categoryName: String(d.categoryName ?? d.category ?? ""),
    subCategoryName: String(d.subCategoryName ?? d.subCategory ?? ""),
    tags: Array.isArray(d.tags) ? d.tags.map(String) : [],
    submittedBy: String(d.submittedBy ?? d.userId ?? "Member"),
    submittedAt: formatDateValue(d.submittedAt ?? d.createdAt),
    status,
    isDuplicateSlug: Boolean(d.isDuplicateSlug),
    rejectionReason: d.rejectionReason ? String(d.rejectionReason) : undefined,
  };
}

function mapDocToDispute(id: string, d: Record<string, unknown>): DisputeReport {
  const rawStatus = String(d.status ?? "open").toLowerCase();
  const status: "open" | "resolved" | "dismissed" =
    rawStatus === "resolved" || rawStatus === "dismissed" ? rawStatus : "open";
  return {
    id,
    targetType: d.targetType === "page" ? "page" : "review",
    targetId: String(d.targetId ?? d.pageId ?? ""),
    targetTitle: String(d.targetTitle ?? d.pageId ?? "Reported Item"),
    reason: String(d.reason ?? "User Report"),
    details: String(d.details ?? d.reason ?? ""),
    reportedBy: String(d.reportedBy ?? d.userId ?? "Member"),
    status,
    createdAt: formatDateValue(d.createdAt),
    resolutionNote: d.resolutionNote ? String(d.resolutionNote) : undefined,
  };
}

function mapDocToUser(id: string, d: Record<string, unknown>): AppUser {
  const pts = Number(d.points ?? 0);
  let level: 1 | 2 | 3 | 4 | 5 = 1;
  if (pts >= 1500) level = 5;
  else if (pts >= 700) level = 4;
  else if (pts >= 300) level = 3;
  else if (pts >= 100) level = 2;

  return {
    uid: String(d.uid ?? id),
    displayName: String(d.displayName ?? "Member"),
    email: String(d.email ?? ""),
    isDeleted: Boolean(d.isDeleted),
    points: pts,
    level,
    badges: Array.isArray(d.badges) ? d.badges.map(String) : [],
    verifiedReviews: Number(d.verifiedReviews ?? 0),
    rejectedProofs: Number(d.rejectedProofs ?? 0),
    approvedPages: Number(d.approvedPages ?? 0),
    anonymizedContentCount: Number(d.anonymizedContentCount ?? 0),
    joinedAt: formatDateValue(d.joinedAt ?? d.createdAt),
  };
}

export function AdminStoreProvider({ children }: { children: ReactNode }) {
  const firebaseReady = isFirebaseConfigured();

  const [categories, setCategories] = useState<CategoryNode[]>(
    firebaseReady ? [] : INITIAL_CATEGORIES
  );
  const [pages, setPages] = useState<PageRecord[]>(
    firebaseReady ? [] : INITIAL_PAGES
  );
  const [reviews, setReviews] = useState<ReviewRecord[]>(
    firebaseReady ? [] : INITIAL_REVIEWS
  );
  const [submissions, setSubmissions] = useState<PageSubmission[]>(
    firebaseReady ? [] : INITIAL_SUBMISSIONS
  );
  const [disputes, setDisputes] = useState<DisputeReport[]>(
    firebaseReady ? [] : INITIAL_DISPUTES
  );
  const [adSlots, setAdSlots] = useState<AdSlotConfig[]>(INITIAL_AD_SLOTS);
  const [users, setUsers] = useState<AppUser[]>(
    firebaseReady ? [] : INITIAL_USERS
  );
  const [syncStatus, setSyncStatus] = useState<StoreSyncStatus>(
    firebaseReady ? "loading" : "demo"
  );
  const [syncError, setSyncError] = useState<string | null>(null);

  const reportError = useCallback((err: unknown, context: string) => {
    const msg = err instanceof Error ? err.message : String(err);
    console.error(`[AdminStore] ${context}:`, err);
    setSyncError(`${context}: ${msg}`);
    setSyncStatus("error");
  }, []);

  const refreshFromFirestore = useCallback(async () => {
    const bundle = getFirebaseClient();
    if (!bundle) {
      setSyncStatus("demo");
      return;
    }

    setSyncStatus("loading");
    setSyncError(null);

    try {
      const [
        pagesSnap,
        catsSnap,
        subsSnap,
        reviewsSnap,
        disputesSnap,
        usersSnap,
        adConfigSnap,
      ] = await Promise.all([
        getDocs(collection(bundle.db, "pages")),
        getDocs(collection(bundle.db, "categories")),
        getDocs(collection(bundle.db, "page_submissions")),
        getDocs(collection(bundle.db, "reviews")),
        getDocs(collection(bundle.db, "disputes")),
        getDocs(collection(bundle.db, "users")),
        getDoc(doc(bundle.db, "meta", "ad_config")),
      ]);

      const loadedPages = pagesSnap.docs
        .map((d) => mapDocToPage(d.id, d.data() as Record<string, unknown>))
        .sort((a, b) => (b.createdAt || "").localeCompare(a.createdAt || ""));
      setPages(loadedPages);

      const loadedCats: CategoryNode[] = catsSnap.docs.map((d) => {
        const data = d.data() as Record<string, unknown>;
        return {
          id: d.id,
          name: String(data.name ?? d.id),
          slug: String(data.slug ?? d.id),
          subCategories: Array.isArray(data.subCategories)
            ? (data.subCategories as CategoryNode["subCategories"])
            : [],
        };
      });
      setCategories(loadedCats.length > 0 ? loadedCats : INITIAL_CATEGORIES);

      setSubmissions(
        subsSnap.docs.map((d) =>
          mapDocToSubmission(d.id, d.data() as Record<string, unknown>)
        )
      );
      setReviews(
        reviewsSnap.docs.map((d) =>
          mapDocToReview(d.id, d.data() as Record<string, unknown>)
        )
      );
      setDisputes(
        disputesSnap.docs.map((d) =>
          mapDocToDispute(d.id, d.data() as Record<string, unknown>)
        )
      );
      setUsers(
        usersSnap.docs.map((d) =>
          mapDocToUser(d.id, d.data() as Record<string, unknown>)
        )
      );

      if (adConfigSnap.exists()) {
        const slots = adConfigSnap.data()?.slots;
        if (Array.isArray(slots) && slots.length > 0) {
          setAdSlots(slots as AdSlotConfig[]);
        }
      }

      setSyncStatus("live");
    } catch (err) {
      reportError(err, "Failed to load live Firestore data");
    }
  }, [reportError]);

  useEffect(() => {
    if (!firebaseReady) return;
    void refreshFromFirestore();
  }, [firebaseReady, refreshFromFirestore]);

  const existingSlugs = useMemo(
    () => new Set(pages.map((p) => p.slug.toLowerCase())),
    [pages]
  );

  const persistCategory = (cat: CategoryNode) => {
    const bundle = getFirebaseClient();
    if (!bundle) return;
    setDoc(doc(bundle.db, "categories", cat.id), {
      ...cat,
      updatedAt: serverTimestamp(),
    }).catch((err) => reportError(err, "Save category failed"));
  };

  const addCategory = (name: string) => {
    const trimmed = name.trim();
    if (!trimmed) return;
    const slug = trimmed.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "");
    const nextCat: CategoryNode = {
      id: `cat_${Date.now()}`,
      name: trimmed,
      slug,
      subCategories: [],
    };
    setCategories((prev) => [...prev, nextCat]);
    persistCategory(nextCat);
  };

  const addSubCategory = (categoryId: string, name: string) => {
    const trimmed = name.trim();
    if (!trimmed) return;
    setCategories((prev) =>
      prev.map((cat) => {
        if (cat.id !== categoryId) return cat;
        const updated: CategoryNode = {
          ...cat,
          subCategories: [
            ...cat.subCategories,
            { id: `sub_${Date.now()}`, name: trimmed, tags: [] },
          ],
        };
        persistCategory(updated);
        return updated;
      })
    );
  };

  const addTag = (categoryId: string, subCategoryId: string, tag: string) => {
    const clean = tag.trim().toLowerCase().replace(/\s+/g, "-");
    if (!clean) return;
    setCategories((prev) =>
      prev.map((cat) => {
        if (cat.id !== categoryId) return cat;
        const updated: CategoryNode = {
          ...cat,
          subCategories: cat.subCategories.map((sub) =>
            sub.id !== subCategoryId || sub.tags.includes(clean)
              ? sub
              : { ...sub, tags: [...sub.tags, clean] }
          ),
        };
        persistCategory(updated);
        return updated;
      })
    );
  };

  const removeTag = (categoryId: string, subCategoryId: string, tag: string) => {
    setCategories((prev) =>
      prev.map((cat) => {
        if (cat.id !== categoryId) return cat;
        const updated: CategoryNode = {
          ...cat,
          subCategories: cat.subCategories.map((sub) =>
            sub.id !== subCategoryId
              ? sub
              : { ...sub, tags: sub.tags.filter((t) => t !== tag) }
          ),
        };
        persistCategory(updated);
        return updated;
      })
    );
  };

  const upsertPage = (page: PageRecord) => {
    let nextPages: PageRecord[] = [];
    setPages((prev) => {
      const exists = prev.some((p) => p.id === page.id);
      nextPages = exists
        ? prev.map((p) => (p.id === page.id ? page : p))
        : [page, ...prev];
      return nextPages;
    });

    const bundle = getFirebaseClient();
    if (!bundle) return;
    void (async () => {
      try {
        await setDoc(
          doc(bundle.db, "pages", page.id),
          toFirestorePageDoc(page),
          { merge: true }
        );
        await syncPageSlug(
          bundle.db,
          page.slug,
          page.id,
          page.normalizedUrl || page.facebookUrl
        );
        await syncHomeFeed(bundle.db, nextPages);
        setSyncStatus("live");
        setSyncError(null);
      } catch (err) {
        reportError(err, "Save page / home_feed sync failed");
      }
    })();
  };

  const deletePage = (pageId: string) => {
    const target = pages.find((p) => p.id === pageId);
    const nextPages = pages.filter((p) => p.id !== pageId);
    setPages(nextPages);

    const bundle = getFirebaseClient();
    if (!bundle) return;
    void (async () => {
      try {
        await deleteDoc(doc(bundle.db, "pages", pageId));
        if (target?.slug) {
          await removePageSlug(bundle.db, target.slug);
        }
        await syncHomeFeed(bundle.db, nextPages);
        setSyncStatus("live");
        setSyncError(null);
      } catch (err) {
        reportError(err, "Delete page failed");
      }
    })();
  };

  const togglePageFlag = (pageId: string, flag: "isSponsored" | "isNewEmerging") => {
    let updatedPage: PageRecord | null = null;
    const nextPages = pages.map((p) => {
      if (p.id !== pageId) return p;
      updatedPage = { ...p, [flag]: !p[flag] };
      return updatedPage;
    });
    setPages(nextPages);

    const bundle = getFirebaseClient();
    if (!bundle || !updatedPage) return;
    const target = updatedPage as PageRecord;
    void (async () => {
      try {
        await updateDoc(doc(bundle.db, "pages", pageId), {
          [flag]: target[flag],
          updatedAt: serverTimestamp(),
        });
        await syncHomeFeed(bundle.db, nextPages);
        setSyncStatus("live");
        setSyncError(null);
      } catch (err) {
        reportError(err, "Toggle page flag failed");
      }
    })();
  };

  const importBulkPages = (rows: CsvImportRow[]): number => {
    const validRows = rows.filter((r) => r.status === "valid");
    if (validRows.length === 0) return 0;
    const today = new Date().toISOString().slice(0, 10);
    const created: PageRecord[] = validRows.map((row, index) => ({
      id: `pg_csv_${Date.now()}_${index}`,
      name: row.name,
      facebookUrl: row.normalizedUrl,
      normalizedUrl: row.normalizedUrl,
      slug: row.slug,
      categoryId: "cat_custom",
      categoryName: row.category,
      subCategoryId: "sub_custom",
      subCategoryName: row.subCategory,
      tags: row.tags,
      weightedRating: 0,
      verifiedReviewCount: 0,
      unconfirmedReviewCount: 0,
      isSponsored: false,
      isNewEmerging: true,
      status: "active",
      createdAt: today,
      createdByLabel: "CSV Bulk Import",
    }));

    const nextPages = [...created, ...pages];
    setPages(nextPages);

    const bundle = getFirebaseClient();
    if (bundle) {
      void (async () => {
        try {
          // Batch write in chunks of 400 (200 pages + 200 slugs = 400 ops max)
          const CHUNK_SIZE = 200;
          for (let i = 0; i < created.length; i += CHUNK_SIZE) {
            const batch = writeBatch(bundle.db);
            const slice = created.slice(i, i + CHUNK_SIZE);
            for (const p of slice) {
              batch.set(doc(bundle.db, "pages", p.id), toFirestorePageDoc(p));
              if (p.slug) {
                batch.set(doc(bundle.db, "page_slugs", p.slug.toLowerCase()), {
                  pageId: p.id,
                  slug: p.slug.toLowerCase(),
                  normalizedUrl: p.normalizedUrl,
                  updatedAt: serverTimestamp(),
                });
              }
            }
            await batch.commit();
          }
          await syncHomeFeed(bundle.db, nextPages);
          setSyncStatus("live");
          setSyncError(null);
        } catch (err) {
          reportError(err, "Bulk CSV Firestore import failed");
        }
      })();
    }

    return created.length;
  };

  const approveProofReview = (reviewId: string) => {
    setReviews((prev) =>
      prev.map((r) =>
        r.id === reviewId ? { ...r, status: "approved", rejectionReason: undefined } : r
      )
    );
    const bundle = getFirebaseClient();
    if (!bundle) return;
    updateDoc(doc(bundle.db, "reviews", reviewId), {
      status: "approved",
      verificationStatus: "VERIFIED",
      rejectionReason: null,
      updatedAt: serverTimestamp(),
    }).catch((err) => reportError(err, "Approve proof review failed"));
  };

  const rejectProofReview = (reviewId: string, reason: string) => {
    setReviews((prev) =>
      prev.map((r) =>
        r.id === reviewId ? { ...r, status: "rejected", rejectionReason: reason } : r
      )
    );
    const bundle = getFirebaseClient();
    if (!bundle) return;
    updateDoc(doc(bundle.db, "reviews", reviewId), {
      status: "rejected",
      verificationStatus: "UNCONFIRMED",
      rejectionReason: reason,
      updatedAt: serverTimestamp(),
    }).catch((err) => reportError(err, "Reject proof review failed"));
  };

  const approveSubmission = (submissionId: string) => {
    const sub = submissions.find((s) => s.id === submissionId);
    if (!sub) return;
    setSubmissions((prev) =>
      prev.map((s) => (s.id === submissionId ? { ...s, status: "approved" } : s))
    );

    const bundle = getFirebaseClient();
    if (bundle) {
      updateDoc(doc(bundle.db, "page_submissions", submissionId), {
        status: "approved",
        updatedAt: serverTimestamp(),
      }).catch((err) => reportError(err, "Approve submission failed"));
    }

    if (!existingSlugs.has(sub.slug.toLowerCase())) {
      upsertPage({
        id: `pg_sub_${Date.now()}`,
        name: sub.pageName,
        facebookUrl: sub.normalizedUrl,
        normalizedUrl: sub.normalizedUrl,
        slug: sub.slug,
        categoryId: "cat_custom",
        categoryName: sub.categoryName,
        subCategoryId: "sub_custom",
        subCategoryName: sub.subCategoryName,
        tags: sub.tags,
        weightedRating: 0,
        verifiedReviewCount: 0,
        unconfirmedReviewCount: 0,
        isSponsored: false,
        isNewEmerging: true,
        status: "active",
        createdAt: new Date().toISOString().slice(0, 10),
        createdByLabel: sub.submittedBy,
      });
    }
  };

  const rejectSubmission = (submissionId: string, reason: string) => {
    setSubmissions((prev) =>
      prev.map((s) =>
        s.id === submissionId ? { ...s, status: "rejected", rejectionReason: reason } : s
      )
    );
    const bundle = getFirebaseClient();
    if (!bundle) return;
    updateDoc(doc(bundle.db, "page_submissions", submissionId), {
      status: "rejected",
      rejectionReason: reason,
      updatedAt: serverTimestamp(),
    }).catch((err) => reportError(err, "Reject submission failed"));
  };

  const resolveDispute = (
    disputeId: string,
    status: "resolved" | "dismissed",
    note: string
  ) => {
    setDisputes((prev) =>
      prev.map((d) =>
        d.id === disputeId ? { ...d, status, resolutionNote: note } : d
      )
    );
    const bundle = getFirebaseClient();
    if (!bundle) return;
    updateDoc(doc(bundle.db, "disputes", disputeId), {
      status,
      resolutionNote: note,
      updatedAt: serverTimestamp(),
    }).catch((err) => reportError(err, "Resolve dispute failed"));
  };

  const toggleAdSlot = (key: AdSlotKey) => {
    const nextSlots = adSlots.map((slot) =>
      slot.key === key ? { ...slot, enabled: !slot.enabled } : slot
    );
    setAdSlots(nextSlots);

    const bundle = getFirebaseClient();
    if (!bundle) return;
    syncAdConfig(bundle.db, nextSlots).catch((err) =>
      reportError(err, "Update ad config failed")
    );
  };

  const purgeDeletedUserContent = (uid: string) => {
    setReviews((prev) => prev.filter((r) => !(r.authorUid === uid && r.isDeletedUser)));
    setPages((prev) =>
      prev.filter((p) => !(p.createdByLabel === "Deleted User" && uid.startsWith("u_deleted")))
    );
    setUsers((prev) =>
      prev.map((u) =>
        u.uid === uid
          ? { ...u, anonymizedContentCount: 0, verifiedReviews: 0, approvedPages: 0 }
          : u
      )
    );
  };

  const value: AdminStoreContextValue = {
    categories,
    pages,
    reviews,
    submissions,
    disputes,
    adSlots,
    users,
    existingSlugs,
    syncStatus,
    syncError,
    refreshFromFirestore,
    addCategory,
    addSubCategory,
    addTag,
    removeTag,
    upsertPage,
    deletePage,
    togglePageFlag,
    importBulkPages,
    approveProofReview,
    rejectProofReview,
    approveSubmission,
    rejectSubmission,
    resolveDispute,
    toggleAdSlot,
    purgeDeletedUserContent,
  };

  return (
    <AdminStoreContext.Provider value={value}>{children}</AdminStoreContext.Provider>
  );
}

export function useAdminStore(): AdminStoreContextValue {
  const ctx = useContext(AdminStoreContext);
  if (!ctx) {
    throw new Error("useAdminStore must be used inside AdminStoreProvider");
  }
  return ctx;
}
