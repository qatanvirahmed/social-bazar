"use client";

import { useMemo, useState } from "react";
import {
  Megaphone,
  Users,
  Download,
  Trash2,
  Search,
  Award,
  AlertCircle,
} from "lucide-react";
import { useAdminStore } from "@/components/AdminStore";
import { StatusBadge } from "@/components/StatusBadge";
import { exportUsersToCsv } from "@/lib/csv-utils";

export default function AdsAndUsersPage() {
  const { adSlots, toggleAdSlot, users, purgeDeletedUserContent } = useAdminStore();
  const [userSearch, setUserSearch] = useState("");
  const [confirmPurgeUid, setConfirmPurgeUid] = useState<string | null>(null);

  const filteredUsers = useMemo(() => {
    const q = userSearch.trim().toLowerCase();
    if (!q) return users;
    return users.filter(
      (u) =>
        u.displayName.toLowerCase().includes(q) ||
        u.email.toLowerCase().includes(q) ||
        u.uid.toLowerCase().includes(q)
    );
  }, [users, userSearch]);

  const totalImpressions = adSlots.reduce((s, a) => s + a.impressions, 0);
  const totalClicks = adSlots.reduce((s, a) => s + a.clicks, 0);
  const avgCtr =
    totalImpressions > 0 ? ((totalClicks / totalImpressions) * 100).toFixed(2) : "0.00";

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">
          Ad Engine & User Controls
        </h1>
        <p className="mt-1 text-sm text-slate-600">
          Toggle native/rewarded ad placements with live CTR metrics, export user records, and manage anonymized{" "}
          <code className="rounded bg-slate-100 px-1 py-0.5 font-mono text-xs">
            Deleted User
          </code>{" "}
          content cleanup.
        </p>
      </div>

      {/* Ad Engine Section */}
      <section className="rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="flex flex-col justify-between gap-2 border-b border-slate-200 p-5 sm:flex-row sm:items-center">
          <div className="flex items-center gap-2">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-orange-50 text-brand-orange">
              <Megaphone className="h-5 w-5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-slate-900">
                Ad Placement Engine
              </h2>
              <p className="text-xs text-slate-500">
                {totalImpressions.toLocaleString()} total impressions ·{" "}
                {totalClicks.toLocaleString()} clicks ({avgCtr}% avg CTR)
              </p>
            </div>
          </div>
          <StatusBadge tone="teal">
            {adSlots.filter((s) => s.enabled).length} / {adSlots.length} active
          </StatusBadge>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full min-w-[680px] text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase tracking-wider text-slate-500">
              <tr>
                <th className="px-5 py-3">Placement Slot</th>
                <th className="px-5 py-3">Format</th>
                <th className="px-5 py-3 text-right">Impressions</th>
                <th className="px-5 py-3 text-right">Clicks</th>
                <th className="px-5 py-3 text-right">CTR</th>
                <th className="px-5 py-3 text-center">Status Toggle</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {adSlots.map((slot) => {
                const ctr =
                  slot.impressions > 0
                    ? ((slot.clicks / slot.impressions) * 100).toFixed(2)
                    : "0.00";
                return (
                  <tr key={slot.key} className="hover:bg-slate-50/70">
                    <td className="px-5 py-3.5">
                      <p className="font-semibold text-slate-900">{slot.label}</p>
                      {slot.dailyCapPerUser ? (
                        <p className="text-[11px] text-teal-700">
                          Server cap: {slot.dailyCapPerUser}/day (Asia/Dhaka)
                        </p>
                      ) : null}
                    </td>
                    <td className="px-5 py-3.5 text-xs text-slate-600">
                      {slot.format}
                    </td>
                    <td className="px-5 py-3.5 text-right font-mono text-xs text-slate-800">
                      {slot.impressions.toLocaleString()}
                    </td>
                    <td className="px-5 py-3.5 text-right font-mono text-xs text-slate-800">
                      {slot.clicks.toLocaleString()}
                    </td>
                    <td className="px-5 py-3.5 text-right font-mono text-xs font-semibold text-brand-teal">
                      {ctr}%
                    </td>
                    <td className="px-5 py-3.5 text-center">
                      <button
                        type="button"
                        role="switch"
                        aria-checked={slot.enabled}
                        onClick={() => toggleAdSlot(slot.key)}
                        className={`relative inline-flex h-6 w-11 items-center rounded-full transition ${
                          slot.enabled ? "bg-brand-orange" : "bg-slate-300"
                        }`}
                      >
                        <span
                          className={`inline-block h-4 w-4 transform rounded-full bg-white transition ${
                            slot.enabled ? "translate-x-6" : "translate-x-1"
                          }`}
                        />
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </section>

      {/* Users Section */}
      <section className="rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="flex flex-col justify-between gap-3 border-b border-slate-200 p-5 sm:flex-row sm:items-center">
          <div className="flex items-center gap-2">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-teal-50 text-brand-teal">
              <Users className="h-5 w-5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-slate-900">
                Users & Anonymized Cleanup
              </h2>
              <p className="text-xs text-slate-500">
                Review levels, badges, CSV export, and permanent purge for{" "}
                Deleted User entries.
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <div className="relative">
              <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
              <input
                type="text"
                value={userSearch}
                onChange={(e) => setUserSearch(e.target.value)}
                placeholder="Search users..."
                className="rounded-lg border border-slate-300 py-2 pl-9 pr-3 text-xs outline-none focus:border-brand-teal"
              />
            </div>
            <button
              type="button"
              onClick={() => exportUsersToCsv(users)}
              className="inline-flex items-center gap-1.5 rounded-lg bg-brand-teal px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-brand-teal-dark"
            >
              <Download className="h-3.5 w-3.5" />
              <span>Export CSV</span>
            </button>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full min-w-[780px] text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase tracking-wider text-slate-500">
              <tr>
                <th className="px-5 py-3">User</th>
                <th className="px-5 py-3">Level & Points</th>
                <th className="px-5 py-3">Badges</th>
                <th className="px-5 py-3">Contributions</th>
                <th className="px-5 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {filteredUsers.map((user) => (
                <tr key={user.uid} className="hover:bg-slate-50/70">
                  <td className="px-5 py-3.5">
                    <div className="flex items-center gap-2">
                      <span className="font-semibold text-slate-900">
                        {user.displayName}
                      </span>
                      {user.isDeleted ? (
                        <StatusBadge tone="slate">Anonymized</StatusBadge>
                      ) : null}
                    </div>
                    <p className="mt-0.5 text-xs text-slate-500">
                      {user.isDeleted ? "PII removed per deletion request" : user.email}
                    </p>
                  </td>
                  <td className="px-5 py-3.5">
                    <StatusBadge tone={user.level >= 4 ? "orange" : "teal"}>
                      L{user.level} · {user.points} pts
                    </StatusBadge>
                  </td>
                  <td className="px-5 py-3.5">
                    {user.badges.length > 0 ? (
                      <div className="flex flex-wrap gap-1">
                        {user.badges.map((b) => (
                          <span
                            key={b}
                            className="inline-flex items-center gap-1 rounded-full bg-orange-50 px-2 py-0.5 text-[11px] font-medium text-orange-800"
                          >
                            <Award className="h-3 w-3" />
                            {b}
                          </span>
                        ))}
                      </div>
                    ) : (
                      <span className="text-xs text-slate-400">None</span>
                    )}
                  </td>
                  <td className="px-5 py-3.5 text-xs text-slate-600">
                    {user.verifiedReviews} verified · {user.approvedPages} pages
                    {user.isDeleted ? (
                      <p className="mt-0.5 font-medium text-red-700">
                        {user.anonymizedContentCount} retained items
                      </p>
                    ) : null}
                  </td>
                  <td className="px-5 py-3.5 text-right">
                    {user.isDeleted && user.anonymizedContentCount > 0 ? (
                      <button
                        type="button"
                        onClick={() => setConfirmPurgeUid(user.uid)}
                        className="inline-flex items-center gap-1 rounded-lg border border-red-200 bg-red-50 px-3 py-1.5 text-xs font-semibold text-red-700 hover:bg-red-100"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                        <span>Purge Content</span>
                      </button>
                    ) : (
                      <span className="text-xs text-slate-400">No action</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      {confirmPurgeUid ? (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-xl">
            <div className="flex items-start gap-3">
              <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-red-50 text-red-600">
                <AlertCircle className="h-5 w-5" />
              </div>
              <div>
                <h3 className="text-base font-bold text-slate-900">
                  Permanently Delete Anonymized Content?
                </h3>
                <p className="mt-1.5 text-xs text-slate-600">
                  This removes all remaining reviews and page ownership attributions marked as{" "}
                  <strong>Deleted User</strong> for UID{" "}
                  <code className="font-mono">{confirmPurgeUid}</code>. This action cannot be undone.
                </p>
              </div>
            </div>
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setConfirmPurgeUid(null)}
                className="rounded-lg border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  purgeDeletedUserContent(confirmPurgeUid);
                  setConfirmPurgeUid(null);
                }}
                className="rounded-lg bg-red-600 px-4 py-2 text-xs font-semibold text-white hover:bg-red-700"
              >
                Confirm Permanent Delete
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
}
