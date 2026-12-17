"use client";

import Link from "next/link";
import {
  Store,
  FilePlus2,
  ShieldCheck,
  AlertTriangle,
  MousePointerClick,
  ArrowRight,
  Eye,
} from "lucide-react";
import { useAdminStore } from "@/components/AdminStore";
import { StatsCard } from "@/components/StatsCard";
import { StatusBadge } from "@/components/StatusBadge";

export default function AdminOverviewPage() {
  const { pages, submissions, reviews, disputes, adSlots } = useAdminStore();

  const pendingSubmissions = submissions.filter((s) => s.status === "pending");
  const pendingProofs = reviews.filter((r) => r.status === "pending");
  const openDisputes = disputes.filter((d) => d.status === "open");
  const totalImpressions = adSlots.reduce((sum, s) => sum + s.impressions, 0);
  const totalClicks = adSlots.reduce((sum, s) => sum + s.clicks, 0);
  const ctr =
    totalImpressions > 0 ? ((totalClicks / totalImpressions) * 100).toFixed(2) : "0.00";

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-end">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Dashboard Overview
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Monitor F-commerce directory growth, proof moderation, disputes, and ad performance.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Link
            href="/bulk-upload"
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 transition hover:bg-slate-50"
          >
            <span>CSV Bulk Import</span>
          </Link>
          <Link
            href="/moderation"
            className="inline-flex items-center gap-1.5 rounded-lg bg-brand-orange px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-brand-orange-dark"
          >
            <span>Review Queue</span>
            <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-5">
        <StatsCard
          label="Directory Pages"
          value={pages.length}
          sublabel={`${pages.filter((p) => p.isSponsored).length} sponsored`}
          icon={Store}
          accent="orange"
        />
        <StatsCard
          label="Pending Submissions"
          value={pendingSubmissions.length}
          sublabel="Awaiting slug check"
          icon={FilePlus2}
          accent="teal"
        />
        <StatsCard
          label="Pending Proofs"
          value={pendingProofs.length}
          sublabel="WebP EXIF-stripped"
          icon={ShieldCheck}
          accent="orange"
        />
        <StatsCard
          label="Open Disputes"
          value={openDisputes.length}
          sublabel="Needs resolution"
          icon={AlertTriangle}
          accent="teal"
        />
        <StatsCard
          label="Ad Impressions"
          value={totalImpressions.toLocaleString()}
          sublabel={`${totalClicks.toLocaleString()} clicks (${ctr}% CTR)`}
          icon={MousePointerClick}
          accent="orange"
        />
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-sm font-bold text-slate-900">
              Pending Proof Reviews
            </h2>
            <Link
              href="/moderation"
              className="text-xs font-semibold text-brand-teal hover:underline"
            >
              Open queue
            </Link>
          </div>
          {pendingProofs.length === 0 ? (
            <p className="rounded-lg bg-slate-50 p-4 text-xs text-slate-500">
              All submitted proofs have been reviewed.
            </p>
          ) : (
            <div className="space-y-3">
              {pendingProofs.map((rev) => (
                <div
                  key={rev.id}
                  className="flex items-start justify-between gap-3 rounded-lg border border-slate-100 bg-slate-50/70 p-3"
                >
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-slate-900">
                      {rev.pageName}
                    </p>
                    <p className="mt-0.5 line-clamp-1 text-xs text-slate-600">
                      {rev.comment}
                    </p>
                    <p className="mt-1 font-mono text-[11px] text-slate-500">
                      {rev.proofPath} ({rev.proofSizeKb} KB)
                    </p>
                  </div>
                  <StatusBadge tone="amber">{rev.rating} star</StatusBadge>
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-sm font-bold text-slate-900">
              Active Ad Slot Snapshot
            </h2>
            <Link
              href="/ads-users"
              className="text-xs font-semibold text-brand-orange hover:underline"
            >
              Manage slots
            </Link>
          </div>
          <div className="space-y-3">
            {adSlots.map((slot) => {
              const slotCtr =
                slot.impressions > 0
                  ? ((slot.clicks / slot.impressions) * 100).toFixed(2)
                  : "0.00";
              return (
                <div
                  key={slot.key}
                  className="flex items-center justify-between rounded-lg border border-slate-100 px-3 py-2.5"
                >
                  <div>
                    <p className="text-sm font-medium text-slate-900">
                      {slot.label}
                    </p>
                    <p className="flex items-center gap-1.5 text-xs text-slate-500">
                      <Eye className="h-3 w-3" />
                      <span>{slot.impressions.toLocaleString()} imp</span>
                      <span>·</span>
                      <span>{slotCtr}% CTR</span>
                    </p>
                  </div>
                  <StatusBadge tone={slot.enabled ? "teal" : "slate"}>
                    {slot.enabled ? "Active" : "Paused"}
                  </StatusBadge>
                </div>
              );
            })}
          </div>
        </section>
      </div>
    </div>
  );
}
