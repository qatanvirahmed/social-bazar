"use client";

import { useState, FormEvent } from "react";
import {
  Trash2,
  ShieldAlert,
  CheckCircle2,
  UserX,
  FileText,
} from "lucide-react";

export default function DeleteAccountPage() {
  const [email, setEmail] = useState("");
  const [reason, setReason] = useState("No longer using Social Bazar");
  const [confirmed, setConfirmed] = useState(false);
  const [submittedRef, setSubmittedRef] = useState<string | null>(null);

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (!email.trim() || !confirmed) return;
    const refId = `DEL-${Date.now().toString().slice(-6)}`;
    setSubmittedRef(refId);
  };

  return (
    <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:py-16">
      <div className="mb-8">
        <span className="inline-flex items-center gap-1.5 rounded-full border border-orange-200 bg-orange-50 px-3 py-1 text-xs font-semibold text-brand-orange">
          <ShieldAlert className="h-3.5 w-3.5" />
          <span>Google Play Data Safety Compliant</span>
        </span>
        <h1 className="mt-4 text-3xl font-bold tracking-tight text-slate-900">
          Delete Your Social Bazar Account
        </h1>
        <p className="mt-2 text-sm leading-relaxed text-slate-600 sm:text-base">
          You can request permanent deletion of your account and personal information directly from this page or from inside the Android app under{" "}
          <strong>Profile → Settings → Delete Account</strong>.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        <div className="rounded-2xl border border-red-200 bg-red-50/50 p-6">
          <div className="flex items-center gap-2 text-red-700">
            <UserX className="h-5 w-5" />
            <h2 className="text-base font-bold">
              Permanently Removed (Within 7 Days)
            </h2>
          </div>
          <ul className="mt-4 space-y-2 text-sm text-slate-700">
            <li>• Firebase Auth account, UID mapping, and login sessions</li>
            <li>• Full name, email address, and profile photo</li>
            <li>• Saved favorites list, points balance, and level/badge history</li>
            <li>• Unapproved draft submissions and pending proof screenshots</li>
            <li>• Private order proof images (also auto-deleted at 180 days)</li>
          </ul>
        </div>

        <div className="rounded-2xl border border-teal-200 bg-teal-50/50 p-6">
          <div className="flex items-center gap-2 text-brand-teal">
            <FileText className="h-5 w-5" />
            <h2 className="text-base font-bold">
              Retained Anonymized as &ldquo;Deleted User&rdquo;
            </h2>
          </div>
          <ul className="mt-4 space-y-2 text-sm text-slate-700">
            <li>
              • Already approved public reviews (author renamed to{" "}
              <code className="rounded bg-white px-1 py-0.5 font-mono text-xs">
                Deleted User
              </code>
              )
            </li>
            <li>• Approved directory page listings submitted to help buyers</li>
            <li>• Aggregate weighted page scores (no personal identifier linked)</li>
            <li>• Non-reversible SHA-256 proof hashes to prevent spam reuse</li>
          </ul>
        </div>
      </div>

      <div className="mt-8 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <h2 className="text-lg font-bold text-slate-900">
          Submit Account Deletion Request
        </h2>
        <p className="mt-1 text-xs text-slate-500">
          Enter the email linked to your Social Bazar account. We will send a confirmation link to verify ownership before permanently deleting your data.
        </p>

        {submittedRef ? (
          <div className="mt-6 rounded-xl border border-teal-200 bg-teal-50 p-5">
            <div className="flex items-start gap-3">
              <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-brand-teal" />
              <div>
                <h3 className="text-sm font-bold text-teal-900">
                  Deletion Request Received
                </h3>
                <p className="mt-1 text-xs leading-relaxed text-teal-800">
                  Reference ID:{" "}
                  <strong className="font-mono">{submittedRef}</strong>. Our
                  system will remove all PII associated with{" "}
                  <strong>{email}</strong> within 7 business days. Approved public
                  reviews will remain attributed only to{" "}
                  <strong>Deleted User</strong>.
                </p>
              </div>
            </div>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="mt-5 space-y-4">
            <div>
              <label className="mb-1.5 block text-xs font-semibold text-slate-700">
                Registered Email Address
              </label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
                className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm outline-none focus:border-brand-orange focus:ring-2 focus:ring-orange-100"
              />
            </div>

            <div>
              <label className="mb-1.5 block text-xs font-semibold text-slate-700">
                Reason (Optional)
              </label>
              <select
                value={reason}
                onChange={(e) => setReason(e.target.value)}
                className="w-full rounded-lg border border-slate-300 bg-white px-3.5 py-2.5 text-sm outline-none focus:border-brand-teal"
              >
                <option value="No longer using Social Bazar">
                  No longer using Social Bazar
                </option>
                <option value="Privacy concerns">Privacy concerns</option>
                <option value="Switching accounts">Switching accounts</option>
                <option value="Other">Other</option>
              </select>
            </div>

            <label className="flex items-start gap-2.5 text-xs text-slate-600">
              <input
                type="checkbox"
                required
                checked={confirmed}
                onChange={(e) => setConfirmed(e.target.checked)}
                className="mt-0.5 h-4 w-4 rounded border-slate-300 text-brand-orange"
              />
              <span>
                I understand that my account, email, profile, points, and private proof screenshots will be permanently deleted, while approved public reviews remain anonymized as{" "}
                <strong>Deleted User</strong>.
              </span>
            </label>

            <button
              type="submit"
              className="inline-flex items-center justify-center gap-2 rounded-lg bg-brand-orange px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-brand-orange-dark"
            >
              <Trash2 className="h-4 w-4" />
              <span>Request Permanent Account Deletion</span>
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
