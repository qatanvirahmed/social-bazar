"use client";

import {
  Sparkles,
  KeyRound,
  BadgeCheck,
  BarChart3,
  MessageSquareReply,
  ShieldCheck,
  Lock,
} from "lucide-react";
import { StatusBadge } from "@/components/StatusBadge";

const CLAIM_STEPS = [
  {
    step: "01",
    title: "Generate 6-Digit Verification Code",
    description:
      "When a seller requests ownership of their Facebook page, Social Bazar issues a time-limited 6-digit code tied to their claim record.",
    icon: KeyRound,
  },
  {
    step: "02",
    title: "Zero-API Meta Screenshot Upload",
    description:
      "The owner temporarily places the code inside their Facebook page bio/post and uploads a Meta Business Suite screenshot directly to private Storage (no Graph API tokens required).",
    icon: BadgeCheck,
  },
  {
    step: "03",
    title: "Admin Approval & Verified Owner Badge",
    description:
      "Admins verify the screenshot and 6-digit match in one click, granting the seller access to their future Owner Console.",
    icon: ShieldCheck,
  },
];

const PLANNED_ANALYTICS = [
  {
    title: "Profile Views & Click-Throughs",
    detail: "Track how many buyers discover the page on Social Bazar and tap through to Messenger or Facebook.",
    icon: BarChart3,
  },
  {
    title: "Official Owner Replies",
    detail: "Allow verified F-commerce sellers to post public responses under reviews without ability to hide or delete criticism.",
    icon: MessageSquareReply,
  },
  {
    title: "Category Benchmark Ranking",
    detail: "Compare weighted Bayesian ratings and proof-verified review velocity against peers in the same micro-category.",
    icon: Sparkles,
  },
];

export default function PhaseTwoPage() {
  return (
    <div className="space-y-6">
      <div className="rounded-2xl border border-orange-200 bg-gradient-to-br from-orange-50 via-white to-teal-50 p-6 sm:p-8">
        <div className="flex flex-wrap items-center gap-2">
          <StatusBadge tone="orange">Phase 2 · Coming Soon</StatusBadge>
          <StatusBadge tone="teal">Zero-API Architecture</StatusBadge>
        </div>
        <h1 className="mt-3 text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
          Zero-API Page Owner Claim & Seller Analytics
        </h1>
        <p className="mt-2 max-w-2xl text-sm leading-relaxed text-slate-600">
          Keep operational costs near zero by verifying real Facebook page owners using a Meta Business Suite screenshot plus a 6-digit verification code—no paid Meta Graph API app review needed.
        </p>
      </div>

      <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 className="text-base font-bold text-slate-900">
          Planned Claim Verification Workflow
        </h2>
        <div className="mt-5 grid grid-cols-1 gap-4 md:grid-cols-3">
          {CLAIM_STEPS.map((item) => {
            const Icon = item.icon;
            return (
              <div
                key={item.step}
                className="rounded-xl border border-slate-200 bg-slate-50/70 p-5"
              >
                <div className="flex items-center justify-between">
                  <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-brand-teal text-white">
                    <Icon className="h-4 w-4" />
                  </div>
                  <span className="font-mono text-xs font-bold text-slate-400">
                    STEP {item.step}
                  </span>
                </div>
                <h3 className="mt-4 text-sm font-bold text-slate-900">
                  {item.title}
                </h3>
                <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
                  {item.description}
                </p>
              </div>
            );
          })}
        </div>
      </section>

      <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-bold text-slate-900">
            Future Page Owner Analytics Preview
          </h2>
          <span className="inline-flex items-center gap-1 text-xs font-medium text-slate-400">
            <Lock className="h-3.5 w-3.5" />
            <span>Read-only preview</span>
          </span>
        </div>

        <div className="mt-4 grid grid-cols-1 gap-4 md:grid-cols-3">
          {PLANNED_ANALYTICS.map((feat) => {
            const Icon = feat.icon;
            return (
              <div
                key={feat.title}
                className="rounded-xl border border-dashed border-slate-300 p-5 opacity-90"
              >
                <Icon className="h-5 w-5 text-brand-orange" />
                <h3 className="mt-3 text-sm font-semibold text-slate-900">
                  {feat.title}
                </h3>
                <p className="mt-1 text-xs leading-relaxed text-slate-600">
                  {feat.detail}
                </p>
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
}
