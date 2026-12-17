import { Timestamp } from 'firebase-admin/firestore';

export type ProofStatus = 'unconfirmed' | 'submitted_proof' | 'verified' | 'rejected';
export type PageStatus = 'approved' | 'suspended' | 'deleted';
export type SubmissionStatus = 'pending' | 'approved' | 'rejected';
export type DisputeStatus = 'open' | 'resolved_upheld' | 'resolved_dismissed';
export type ReviewVisibility = 'public' | 'hidden' | 'removed';

export type PointsReason =
  | 'page_approved'
  | 'review_unconfirmed'
  | 'review_proof_submitted'
  | 'review_proof_approved'
  | 'review_proof_rejected'
  | 'rewarded_ad'
  | 'admin_adjustment'
  | 'redemption';

export interface PageSlugDoc {
  normalizedFbKey: string;
  normalizedUrl: string;
  pageId: string | null;
  submissionId: string | null;
  status: 'pending' | 'approved';
  createdAt: Timestamp;
  updatedAt: Timestamp;
}

export interface PageDoc {
  id: string;
  name: string;
  category: string;
  facebookUrl: string;
  normalizedUrl: string;
  normalizedFbKey: string;
  description?: string;
  phone?: string;
  location?: string;
  status: PageStatus;
  submittedBy: string;
  submittedByName: string;
  isSponsored: boolean;
  isEmerging: boolean;
  likeCount: number;
  reviewCount: number;
  verifiedReviewCount: number;
  weightedVoteSum: number;
  weightedScoreSum: number;
  rawWeightedAverage: number;
  weightedRating: number;
  createdAt: Timestamp;
  updatedAt: Timestamp;
}

export interface PageSubmissionDoc {
  id: string;
  name: string;
  category: string;
  facebookUrl: string;
  normalizedUrl: string;
  normalizedFbKey: string;
  description?: string;
  phone?: string;
  location?: string;
  submittedBy: string;
  submittedByName: string;
  status: SubmissionStatus;
  rejectionReason?: string;
  reviewedBy?: string;
  reviewedAt?: Timestamp;
  approvedPageId?: string;
  createdAt: Timestamp;
  updatedAt: Timestamp;
}

export interface ReviewDoc {
  id: string;
  pageId: string;
  authorId: string;
  authorName: string;
  rating: number; // 1..5
  comment: string;
  visibility: ReviewVisibility;
  proofStatus: ProofStatus;
  proofPath?: string; // proofs/{YYYY-MM}/{reviewId}.webp
  proofSha256?: string;
  proofRejectionReason?: string;
  proofSubmittedAt?: Timestamp;
  proofReviewedBy?: string;
  proofReviewedAt?: Timestamp;
  pointsAwardedForSubmission: number;
  pointsAwardedForVerification: number;
  disputeCount: number;
  createdAt: Timestamp;
  updatedAt: Timestamp;
}

export interface ProofHashDoc {
  sha256: string;
  reviewId: string;
  pageId: string;
  uploadedBy: string;
  proofPath: string;
  createdAt: Timestamp;
}

export interface UserDoc {
  uid: string;
  displayName: string;
  email: string | null;
  photoURL: string | null;
  pointsBalance: number;
  lifetimePoints: number;
  level: number;
  levelLabel: string;
  badges: string[];
  approvedPagesCount: number;
  verifiedReviewsCount: number;
  rejectedProofsCount: number;
  isTop10Contributor: boolean;
  isDeleted: boolean;
  createdAt: Timestamp;
  updatedAt: Timestamp;
}

export interface PointsLedgerDoc {
  id: string;
  userId: string;
  delta: number;
  reason: PointsReason;
  referenceId: string;
  referenceType: 'page' | 'review' | 'ad' | 'admin' | 'redemption';
  dhakaDate: string; // YYYY-MM-DD in Asia/Dhaka
  monthKey: string;  // YYYY-MM in Asia/Dhaka
  note?: string;
  createdAt: Timestamp;
}

export interface AdRewardDailyDoc {
  userId: string;
  dhakaDate: string;
  count: number;
  lastClaimedAt: Timestamp;
  adUnitIds: string[];
}

export interface DailyCapDoc {
  userId: string;
  dhakaDate: string;
  unconfirmedReviewPointsCount: number;
  updatedAt: Timestamp;
}

export interface DisputeDoc {
  id: string;
  reviewId: string;
  pageId: string;
  reportedBy: string;
  reason: string;
  details?: string;
  status: DisputeStatus;
  resolvedBy?: string;
  resolvedAt?: Timestamp;
  resolutionNote?: string;
  createdAt: Timestamp;
}

export interface HomeFeedItem {
  id: string;
  name: string;
  category: string;
  facebookUrl: string;
  normalizedFbKey: string;
  weightedRating: number;
  rawWeightedAverage: number;
  reviewCount: number;
  verifiedReviewCount: number;
  likeCount: number;
  isSponsored: boolean;
  isEmerging: boolean;
  submittedByName: string;
}

export interface HomeFeedDoc {
  topRated: HomeFeedItem[];
  mostLiked: HomeFeedItem[];
  sponsored: HomeFeedItem[];
  newEmerging: HomeFeedItem[];
  recommended: HomeFeedItem[];
  globalMeanC: number;
  priorWeightM: number;
  totalApprovedPages: number;
  computedAt: Timestamp;
}

export interface LeaderboardEntry {
  rank: number;
  userId: string;
  displayName: string;
  monthlyPoints: number;
  level: number;
  badges: string[];
}

export interface LeaderboardDoc {
  monthKey: string;
  entries: LeaderboardEntry[];
  totalParticipants: number;
  computedAt: Timestamp;
}
