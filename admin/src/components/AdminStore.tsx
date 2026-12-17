"use client";

import { createContext, useContext, useMemo, useState, ReactNode } from "react";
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

interface AdminStoreContextValue {
  categories: CategoryNode[];
  pages: PageRecord[];
  reviews: ReviewRecord[];
  submissions: PageSubmission[];
  disputes: DisputeReport[];
  adSlots: AdSlotConfig[];
  users: AppUser[];
  existingSlugs: Set<string>;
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

export function AdminStoreProvider({ children }: { children: ReactNode }) {
  const [categories, setCategories] = useState<CategoryNode[]>(INITIAL_CATEGORIES);
  const [pages, setPages] = useState<PageRecord[]>(INITIAL_PAGES);
  const [reviews, setReviews] = useState<ReviewRecord[]>(INITIAL_REVIEWS);
  const [submissions, setSubmissions] = useState<PageSubmission[]>(INITIAL_SUBMISSIONS);
  const [disputes, setDisputes] = useState<DisputeReport[]>(INITIAL_DISPUTES);
  const [adSlots, setAdSlots] = useState<AdSlotConfig[]>(INITIAL_AD_SLOTS);
  const [users, setUsers] = useState<AppUser[]>(INITIAL_USERS);

  const existingSlugs = useMemo(
    () => new Set(pages.map((p) => p.slug.toLowerCase())),
    [pages]
  );

  const addCategory = (name: string) => {
    const trimmed = name.trim();
    if (!trimmed) return;
    const slug = trimmed.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "");
    setCategories((prev) => [
      ...prev,
      { id: `cat_${Date.now()}`, name: trimmed, slug, subCategories: [] },
    ]);
  };

  const addSubCategory = (categoryId: string, name: string) => {
    const trimmed = name.trim();
    if (!trimmed) return;
    setCategories((prev) =>
      prev.map((cat) =>
        cat.id === categoryId
          ? {
              ...cat,
              subCategories: [
                ...cat.subCategories,
                { id: `sub_${Date.now()}`, name: trimmed, tags: [] },
              ],
            }
          : cat
      )
    );
  };

  const addTag = (categoryId: string, subCategoryId: string, tag: string) => {
    const clean = tag.trim().toLowerCase().replace(/\s+/g, "-");
    if (!clean) return;
    setCategories((prev) =>
      prev.map((cat) =>
        cat.id !== categoryId
          ? cat
          : {
              ...cat,
              subCategories: cat.subCategories.map((sub) =>
                sub.id !== subCategoryId || sub.tags.includes(clean)
                  ? sub
                  : { ...sub, tags: [...sub.tags, clean] }
              ),
            }
      )
    );
  };

  const removeTag = (categoryId: string, subCategoryId: string, tag: string) => {
    setCategories((prev) =>
      prev.map((cat) =>
        cat.id !== categoryId
          ? cat
          : {
              ...cat,
              subCategories: cat.subCategories.map((sub) =>
                sub.id !== subCategoryId
                  ? sub
                  : { ...sub, tags: sub.tags.filter((t) => t !== tag) }
              ),
            }
      )
    );
  };

  const upsertPage = (page: PageRecord) => {
    setPages((prev) => {
      const exists = prev.some((p) => p.id === page.id);
      if (exists) return prev.map((p) => (p.id === page.id ? page : p));
      return [page, ...prev];
    });
  };

  const deletePage = (pageId: string) => {
    setPages((prev) => prev.filter((p) => p.id !== pageId));
  };

  const togglePageFlag = (pageId: string, flag: "isSponsored" | "isNewEmerging") => {
    setPages((prev) =>
      prev.map((p) => (p.id === pageId ? { ...p, [flag]: !p[flag] } : p))
    );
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
    setPages((prev) => [...created, ...prev]);
    return created.length;
  };

  const approveProofReview = (reviewId: string) => {
    setReviews((prev) =>
      prev.map((r) =>
        r.id === reviewId ? { ...r, status: "approved", rejectionReason: undefined } : r
      )
    );
  };

  const rejectProofReview = (reviewId: string, reason: string) => {
    setReviews((prev) =>
      prev.map((r) =>
        r.id === reviewId ? { ...r, status: "rejected", rejectionReason: reason } : r
      )
    );
  };

  const approveSubmission = (submissionId: string) => {
    const sub = submissions.find((s) => s.id === submissionId);
    if (!sub) return;
    setSubmissions((prev) =>
      prev.map((s) => (s.id === submissionId ? { ...s, status: "approved" } : s))
    );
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
  };

  const toggleAdSlot = (key: AdSlotKey) => {
    setAdSlots((prev) =>
      prev.map((slot) => (slot.key === key ? { ...slot, enabled: !slot.enabled } : slot))
    );
  };

  const purgeDeletedUserContent = (uid: string) => {
    setReviews((prev) => prev.filter((r) => !(r.authorUid === uid && r.isDeletedUser)));
    setPages((prev) =>
      prev.filter((p) => !(p.createdByLabel === "Deleted User" && uid.startsWith("u_deleted")))
    );
    setUsers((prev) =>
      prev.map((u) => (u.uid === uid ? { ...u, anonymizedContentCount: 0, verifiedReviews: 0, approvedPages: 0 } : u))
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
