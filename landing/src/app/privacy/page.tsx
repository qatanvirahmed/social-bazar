import Link from "next/link";

export default function PrivacyPolicyPage() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-12 sm:px-6 lg:py-16">
      <p className="text-xs font-semibold uppercase tracking-wider text-brand-teal">
        Legal Document · Skeleton
      </p>
      <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-900">
        Privacy Policy
      </h1>
      <p className="mt-2 text-sm text-slate-500">
        Last updated: December 2026
      </p>

      <div className="mt-8 space-y-6 text-sm leading-relaxed text-slate-700">
        <section>
          <h2 className="text-base font-bold text-slate-900">
            1. Information We Collect
          </h2>
          <p className="mt-2">
            Social Bazar collects basic account details (email and display name via Firebase Auth), submitted Facebook page links, review text/ratings, and optional order proof screenshots for moderation.
          </p>
        </section>

        <section>
          <h2 className="text-base font-bold text-slate-900">
            2. Private Proof Screenshots & 180-Day Auto-Deletion
          </h2>
          <p className="mt-2">
            Uploaded order proof screenshots are compressed to WebP on-device with EXIF metadata stripped prior to upload. Proofs are stored in a private Firebase Storage bucket accessible only to authorized moderators and are automatically purged after 180 days. Non-reversible SHA-256 hashes may be retained to prevent duplicate submissions.
          </p>
        </section>

        <section>
          <h2 className="text-base font-bold text-slate-900">
            3. Advertising & Analytics
          </h2>
          <p className="mt-2">
            Social Bazar displays native and optional rewarded ads to keep the directory free. Ad impressions and clicks are tracked in aggregate without selling personal review histories.
          </p>
        </section>

        <section>
          <h2 className="text-base font-bold text-slate-900">
            4. Account Deletion & User Rights
          </h2>
          <p className="mt-2">
            You can request full PII deletion at any time on our{" "}
            <Link href="/delete-account" className="font-semibold text-brand-orange underline">
              Account Deletion page
            </Link>
            . Approved public reviews remain anonymized as <strong>Deleted User</strong>.
          </p>
        </section>
      </div>
    </div>
  );
}
