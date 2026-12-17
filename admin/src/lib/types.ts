export interface SubCategoryNode {
  id: string;
  name: string;
  tags: string[];
}

export interface CategoryNode {
  id: string;
  name: string;
  slug: string;
  subCategories: SubCategoryNode[];
}

export interface PageRecord {
  id: string;
  name: string;
  facebookUrl: string;
  normalizedUrl: string;
  slug: string;
  categoryId: string;
  categoryName: string;
  subCategoryId: string;
  subCategoryName: string;
  tags: string[];
  weightedRating: number;
  verifiedReviewCount: number;
  unconfirmedReviewCount: number;
  isSponsored: boolean;
  isNewEmerging: boolean;
  status: "active" | "suspended";
  createdAt: string;
  createdByLabel: string;
}

export type ProofStatus = "pending" | "approved" | "rejected";

export interface ReviewRecord {
  id: string;
  pageId: string;
  pageName: string;
  authorUid: string;
  authorLabel: string;
  isDeletedUser: boolean;
  rating: number;
  comment: string;
  proofPath: string;
  proofSizeKb: number;
  proofHash: string;
  exifStripped: boolean;
  expiresAt: string;
  status: ProofStatus;
  rejectionReason?: string;
  createdAt: string;
}

export interface PageSubmission {
  id: string;
  pageName: string;
  facebookUrl: string;
  normalizedUrl: string;
  slug: string;
  categoryName: string;
  subCategoryName: string;
  tags: string[];
  submittedBy: string;
  submittedAt: string;
  status: "pending" | "approved" | "rejected";
  isDuplicateSlug: boolean;
  rejectionReason?: string;
}

export interface DisputeReport {
  id: string;
  targetType: "review" | "page";
  targetId: string;
  targetTitle: string;
  reason: string;
  details: string;
  reportedBy: string;
  status: "open" | "resolved" | "dismissed";
  createdAt: string;
  resolutionNote?: string;
}

export type AdSlotKey = "home" | "trending" | "favorites" | "profile" | "rewarded";

export interface AdSlotConfig {
  key: AdSlotKey;
  label: string;
  format: "Native Banner" | "Interstitial" | "Rewarded Video";
  enabled: boolean;
  impressions: number;
  clicks: number;
  dailyCapPerUser?: number;
}

export interface AppUser {
  uid: string;
  displayName: string;
  email: string;
  isDeleted: boolean;
  points: number;
  level: 1 | 2 | 3 | 4 | 5;
  badges: string[];
  verifiedReviews: number;
  rejectedProofs: number;
  approvedPages: number;
  anonymizedContentCount: number;
  joinedAt: string;
}

export interface CsvImportRow {
  rowNumber: number;
  name: string;
  rawUrl: string;
  normalizedUrl: string;
  slug: string;
  category: string;
  subCategory: string;
  tags: string[];
  status: "valid" | "duplicate_db" | "duplicate_csv" | "invalid";
  issue?: string;
}

export const REJECTION_REASONS = [
  "Blurry or unreadable screenshot",
  "Missing order ID or transaction details",
  "Page name does not match proof",
  "Duplicate or reused screenshot hash",
  "Suspected edited or fabricated proof",
  "Unrelated image uploaded",
] as const;

export const PAGE_REJECTION_REASONS = [
  "Duplicate Facebook page",
  "Invalid or broken Facebook URL",
  "Not a valid F-commerce or business page",
  "Insufficient category information",
  "Policy violation or spam",
] as const;
