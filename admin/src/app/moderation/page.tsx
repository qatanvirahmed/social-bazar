"use client";

import { useState } from "react";
import {
  ShieldCheck,
  CheckCircle2,
  XCircle,
  FilePlus2,
  AlertTriangle,
  Lock,
  Image as ImageIcon,
  ExternalLink,
  X,
} from "lucide-react";
import { useAdminStore } from "@/components/AdminStore";
import { StatusBadge } from "@/components/StatusBadge";
import {
  PAGE_REJECTION_REASONS,
  REJECTION_REASONS,
  ReviewRecord,
} from "@/lib/types";
import { resolveProofSignedUrl } from "@/lib/firebase";

export default function ModerationQueuePage() {
  const {
    reviews,
    submissions,
    disputes,
    approveProofReview,
    rejectProofReview,
    approveSubmission,
    rejectSubmission,
    resolveDispute,
  } = useAdminStore();

  const [tab, setTab] = useState<"proofs" | "submissions" | "disputes">("proofs");
  const [selectedProof, setSelectedProof] = useState<ReviewRecord | null>(null);
  const [signedUrl, setSignedUrl] = useState<string | null>(null);
  const [loadingUrl, setLoadingUrl] = useState(false);

  const [reviewReasons, setReviewReasons] = useState<Record<string, string>>({});
  const [subReasons, setSubReasons] = useState<Record<string, string>>({});
  const [disputeNotes, setDisputeNotes] = useState<Record<string, string>>({});

  const pendingProofs = reviews.filter((r) => r.status === "pending").length;
  const pendingSubs = submissions.filter((s) => s.status === "pending").length;
  const openDisputes = disputes.filter((d) => d.status === "open").length;

  const openProofViewer = async (review: ReviewRecord) => {
    setSelectedProof(review);
    setSignedUrl(null);
    setLoadingUrl(true);
    const url = await resolveProofSignedUrl(review.proofPath);
    setSignedUrl(url);
    setLoadingUrl(false);
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">
          Proof Verification & Moderation Queue
        </h1>
        <p className="mt-1 text-sm text-slate-600">
          Inspect private WebP proofs stored under{" "}
          <code className="rounded bg-slate-100 px-1 py-0.5 font-mono text-xs">
            proofs/&#123;YYYY-MM&#125;/&#123;reviewId&#125;.webp
          </code>
          , approve page requests, and resolve community disputes.
        </p>
      </div>

      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() => setTab("proofs")}
          className={`inline-flex items-center gap-2 rounded-lg border px-4 py-2 text-xs font-semibold transition ${
            tab === "proofs"
              ? "border-brand-orange bg-brand-orange text-white"
              : "border-slate-200 bg-white text-slate-700 hover:bg-slate-50"
          }`}
        >
          <ShieldCheck className="h-4 w-4" />
          <span>Proof Reviews ({pendingProofs})</span>
        </button>
        <button
          type="button"
          onClick={() => setTab("submissions")}
          className={`inline-flex items-center gap-2 rounded-lg border px-4 py-2 text-xs font-semibold transition ${
            tab === "submissions"
              ? "border-brand-teal bg-brand-teal text-white"
              : "border-slate-200 bg-white text-slate-700 hover:bg-slate-50"
          }`}
        >
          <FilePlus2 className="h-4 w-4" />
          <span>Page Requests ({pendingSubs})</span>
        </button>
        <button
          type="button"
          onClick={() => setTab("disputes")}
          className={`inline-flex items-center gap-2 rounded-lg border px-4 py-2 text-xs font-semibold transition ${
            tab === "disputes"
              ? "border-slate-900 bg-slate-900 text-white"
              : "border-slate-200 bg-white text-slate-700 hover:bg-slate-50"
          }`}
        >
          <AlertTriangle className="h-4 w-4" />
          <span>Reports & Disputes ({openDisputes})</span>
        </button>
      </div>

      {tab === "proofs" ? (
        <div className="space-y-4">
          {reviews.map((review) => {
            const chosenReason =
              reviewReasons[review.id] ?? REJECTION_REASONS[0];
            return (
              <div
                key={review.id}
                className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-col justify-between gap-4 lg:flex-row">
                  <div className="min-w-0 flex-1 space-y-2">
                    <div className="flex flex-wrap items-center gap-2">
                      <h2 className="text-base font-bold text-slate-900">
                        {review.pageName}
                      </h2>
                      <StatusBadge
                        tone={
                          review.status === "approved"
                            ? "green"
                            : review.status === "rejected"
                            ? "red"
                            : "amber"
                        }
                      >
                        {review.status}
                      </StatusBadge>
                      <StatusBadge tone="orange">{review.rating} / 5</StatusBadge>
                      {review.isDeletedUser ? (
                        <StatusBadge tone="slate">Deleted User</StatusBadge>
                      ) : null}
                    </div>

                    <p className="text-sm text-slate-700">{review.comment}</p>

                    <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-slate-500">
                      <span>Author: {review.authorLabel}</span>
                      <span>Submitted: {review.createdAt}</span>
                      <span className="font-mono">{review.proofPath}</span>
                      <span>{review.proofSizeKb} KB WebP</span>
                      <span>TTL delete: {review.expiresAt}</span>
                    </div>

                    {review.rejectionReason ? (
                      <p className="rounded-lg bg-red-50 px-3 py-1.5 text-xs text-red-700">
                        Rejected reason: {review.rejectionReason}
                      </p>
                    ) : null}
                  </div>

                  <div className="flex w-full flex-col gap-2.5 lg:w-80">
                    <button
                      type="button"
                      onClick={() => openProofViewer(review)}
                      className="inline-flex items-center justify-center gap-2 rounded-lg border border-teal-200 bg-teal-50 px-3 py-2 text-xs font-semibold text-brand-teal hover:bg-teal-100"
                    >
                      <ImageIcon className="h-4 w-4" />
                      <span>View Private Proof (Signed URL)</span>
                    </button>

                    <div className="flex gap-2">
                      <button
                        type="button"
                        disabled={review.status === "approved"}
                        onClick={() => approveProofReview(review.id)}
                        className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-lg bg-brand-teal px-3 py-2 text-xs font-semibold text-white transition hover:bg-brand-teal-dark disabled:opacity-40"
                      >
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        <span>Approve (+15 pts)</span>
                      </button>
                      <button
                        type="button"
                        disabled={review.status === "rejected"}
                        onClick={() => rejectProofReview(review.id, chosenReason)}
                        className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-lg bg-red-600 px-3 py-2 text-xs font-semibold text-white transition hover:bg-red-700 disabled:opacity-40"
                      >
                        <XCircle className="h-3.5 w-3.5" />
                        <span>Reject (-10 pts)</span>
                      </button>
                    </div>

                    <select
                      value={chosenReason}
                      onChange={(e) =>
                        setReviewReasons((prev) => ({
                          ...prev,
                          [review.id]: e.target.value,
                        }))
                      }
                      className="w-full rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-700"
                      aria-label="Rejection reason"
                    >
                      {REJECTION_REASONS.map((reason) => (
                        <option key={reason} value={reason}>
                          {reason}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      ) : null}

      {tab === "submissions" ? (
        <div className="space-y-4">
          {submissions.map((sub) => {
            const chosenReason =
              subReasons[sub.id] ?? PAGE_REJECTION_REASONS[0];
            return (
              <div
                key={sub.id}
                className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-col justify-between gap-4 lg:flex-row">
                  <div className="space-y-1.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <h2 className="text-base font-bold text-slate-900">
                        {sub.pageName}
                      </h2>
                      <StatusBadge
                        tone={
                          sub.status === "approved"
                            ? "green"
                            : sub.status === "rejected"
                            ? "red"
                            : "amber"
                        }
                      >
                        {sub.status}
                      </StatusBadge>
                      {sub.isDuplicateSlug ? (
                        <StatusBadge tone="red">Duplicate Slug</StatusBadge>
                      ) : (
                        <StatusBadge tone="teal">Unique Slug</StatusBadge>
                      )}
                    </div>
                    <p className="flex items-center gap-1.5 font-mono text-xs text-slate-600">
                      <span>{sub.normalizedUrl}</span>
                      <a
                        href={sub.normalizedUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="text-brand-teal hover:underline"
                      >
                        <ExternalLink className="h-3.5 w-3.5" />
                      </a>
                    </p>
                    <p className="text-xs text-slate-500">
                      {sub.categoryName} → {sub.subCategoryName} · Submitted by{" "}
                      {sub.submittedBy} on {sub.submittedAt}
                    </p>
                    {sub.rejectionReason ? (
                      <p className="rounded-lg bg-red-50 px-3 py-1.5 text-xs text-red-700">
                        Rejected: {sub.rejectionReason}
                      </p>
                    ) : null}
                  </div>

                  <div className="flex w-full flex-col gap-2 lg:w-72">
                    <div className="flex gap-2">
                      <button
                        type="button"
                        disabled={sub.status === "approved" || sub.isDuplicateSlug}
                        onClick={() => approveSubmission(sub.id)}
                        className="flex-1 rounded-lg bg-brand-teal px-3 py-2 text-xs font-semibold text-white hover:bg-brand-teal-dark disabled:opacity-40"
                      >
                        Approve (+50 pts)
                      </button>
                      <button
                        type="button"
                        disabled={sub.status === "rejected"}
                        onClick={() => rejectSubmission(sub.id, chosenReason)}
                        className="flex-1 rounded-lg bg-red-600 px-3 py-2 text-xs font-semibold text-white hover:bg-red-700 disabled:opacity-40"
                      >
                        Reject
                      </button>
                    </div>
                    <select
                      value={chosenReason}
                      onChange={(e) =>
                        setSubReasons((prev) => ({
                          ...prev,
                          [sub.id]: e.target.value,
                        }))
                      }
                      className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-700"
                    >
                      {PAGE_REJECTION_REASONS.map((r) => (
                        <option key={r} value={r}>
                          {r}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      ) : null}

      {tab === "disputes" ? (
        <div className="space-y-4">
          {disputes.map((dsp) => (
            <div
              key={dsp.id}
              className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div className="flex flex-col justify-between gap-4 lg:flex-row">
                <div className="space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-base font-bold text-slate-900">
                      {dsp.targetTitle}
                    </h2>
                    <StatusBadge
                      tone={
                        dsp.status === "resolved"
                          ? "green"
                          : dsp.status === "dismissed"
                          ? "slate"
                          : "orange"
                      }
                    >
                      {dsp.status}
                    </StatusBadge>
                    <StatusBadge tone="teal">{dsp.targetType}</StatusBadge>
                  </div>
                  <p className="text-xs font-semibold text-slate-700">
                    Reason: {dsp.reason}
                  </p>
                  <p className="text-sm text-slate-600">{dsp.details}</p>
                  <p className="text-xs text-slate-500">
                    Reported by {dsp.reportedBy} · {dsp.createdAt}
                  </p>
                  {dsp.resolutionNote ? (
                    <p className="rounded-lg bg-slate-100 px-3 py-1.5 text-xs text-slate-700">
                      Resolution note: {dsp.resolutionNote}
                    </p>
                  ) : null}
                </div>

                <div className="flex w-full flex-col gap-2 lg:w-72">
                  <input
                    type="text"
                    value={disputeNotes[dsp.id] ?? ""}
                    onChange={(e) =>
                      setDisputeNotes((prev) => ({
                        ...prev,
                        [dsp.id]: e.target.value,
                      }))
                    }
                    placeholder="Optional resolution note..."
                    className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs outline-none focus:border-brand-teal"
                  />
                  <div className="flex gap-2">
                    <button
                      type="button"
                      disabled={dsp.status === "resolved"}
                      onClick={() =>
                        resolveDispute(
                          dsp.id,
                          "resolved",
                          disputeNotes[dsp.id] || "Action taken by moderator"
                        )
                      }
                      className="flex-1 rounded-lg bg-brand-orange px-3 py-2 text-xs font-semibold text-white hover:bg-brand-orange-dark disabled:opacity-40"
                    >
                      Mark Resolved
                    </button>
                    <button
                      type="button"
                      disabled={dsp.status === "dismissed"}
                      onClick={() =>
                        resolveDispute(
                          dsp.id,
                          "dismissed",
                          disputeNotes[dsp.id] || "Dismissed after review"
                        )
                      }
                      className="flex-1 rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-40"
                    >
                      Dismiss
                    </button>
                  </div>
                </div>
              </div>
            </div>
          ))}
        </div>
      ) : null}

      {selectedProof ? (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4">
          <div className="w-full max-w-xl rounded-2xl border border-slate-200 bg-white p-6 shadow-xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <h2 className="text-base font-bold text-slate-900">
                  Private Proof Screenshot
                </h2>
                <p className="mt-0.5 font-mono text-xs text-slate-500">
                  {selectedProof.proofPath}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setSelectedProof(null)}
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-4 flex min-h-[260px] flex-col items-center justify-center rounded-xl border border-slate-200 bg-slate-50 p-6 text-center">
              {loadingUrl ? (
                <p className="text-xs text-slate-500">
                  Requesting short-lived signed URL from Storage...
                </p>
              ) : signedUrl ? (
                <img
                  src={signedUrl}
                  alt={`Proof for ${selectedProof.pageName}`}
                  className="max-h-80 rounded-lg border border-slate-200 object-contain"
                />
              ) : (
                <div className="max-w-sm space-y-2">
                  <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-teal-50 text-brand-teal">
                    <Lock className="h-6 w-6" />
                  </div>
                  <p className="text-sm font-semibold text-slate-800">
                    Demo Preview Mode (Private Bucket)
                  </p>
                  <p className="text-xs text-slate-500">
                    In live Firebase mode with <code className="font-mono">admin==true</code>,
                    this modal renders the authorized WebP URL from Storage with EXIF metadata
                    already stripped.
                  </p>
                  <div className="rounded-lg border border-slate-200 bg-white p-3 text-left text-[11px] text-slate-600">
                    <p>SHA-256 hash: <span className="font-mono">{selectedProof.proofHash}</span></p>
                    <p className="mt-1">Compressed size: {selectedProof.proofSizeKb} KB (WebP)</p>
                    <p className="mt-1">EXIF stripped: {selectedProof.exifStripped ? "Yes" : "No"}</p>
                    <p className="mt-1">Auto-delete TTL: {selectedProof.expiresAt} (180 days)</p>
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
}
