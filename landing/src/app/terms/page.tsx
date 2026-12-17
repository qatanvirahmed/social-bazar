import Link from "next/link";

export default function TermsOfServicePage() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-12 sm:px-6 lg:py-16">
      <p className="text-xs font-semibold uppercase tracking-wider text-brand-orange">
        Legal Document · Skeleton
      </p>
      <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-900">
        Terms of Service
      </h1>
      <p className="mt-2 text-sm text-slate-500">
        Last updated: December 2026
      </p>

      <div className="mt-8 space-y-6 text-sm leading-relaxed text-slate-700">
        <section>
          <h2 className="text-base font-bold text-slate-900">
            1. Honest Community Reviews
          </h2>
          <p className="mt-2">
            Users agree to submit truthful reviews based on real interactions or purchases. Fabricated reviews, competitor attacks, or doctored screenshots may result in rejection, point deductions, or account suspension.
          </p>
        </section>

        <section>
          <h2 className="text-base font-bold text-slate-900">
            2. Proof Verification & Gamification
          </h2>
          <p className="mt-2">
            Points, levels (L1–L5), and badges are non-monetary community reputation signals. Daily caps apply to rewarded ads and point-earning reviews, and moderators may reverse points for rejected proofs.
          </p>
        </section>

        <section>
          <h2 className="text-base font-bold text-slate-900">
            3. Moderation & Dispute Resolution
          </h2>
          <p className="mt-2">
            Social Bazar moderators review reported content and disputes to maintain neutrality. Business owners may request dispute reviews but cannot pay to hide or delete legitimate negative feedback.
          </p>
        </section>

        <section>
          <h2 className="text-base font-bold text-slate-900">
            4. Privacy & Data Deletion
          </h2>
          <p className="mt-2">
            Use of Social Bazar is also governed by our{" "}
            <Link href="/privacy" className="font-semibold text-brand-teal underline">
              Privacy Policy
            </Link>{" "}
            and{" "}
            <Link href="/delete-account" className="font-semibold text-brand-orange underline">
              Account Deletion policy
            </Link>
            .
          </p>
        </section>
      </div>
    </div>
  );
}
