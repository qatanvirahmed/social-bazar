"use client";

import Link from "next/link";
import { SocialBazarLogo } from "./Logo";
import { useLanguage } from "./LanguageContext";

export function SiteFooter() {
  const { t } = useLanguage();

  return (
    <footer className="border-t border-slate-200 bg-slate-50">
      <div className="mx-auto flex max-w-6xl flex-col items-start justify-between gap-6 px-4 py-10 sm:flex-row sm:items-center sm:px-6">
        <div className="flex items-center gap-3">
          <SocialBazarLogo className="h-8 w-8" />
          <div>
            <p className="text-sm font-bold text-slate-900">Social Bazar</p>
            <p className="text-xs text-slate-500">{t.footer.tagline}</p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-5 text-xs font-medium text-slate-600">
          <Link href="/delete-account" className="hover:text-brand-teal">
            {t.footer.deleteAccount}
          </Link>
          <Link href="/privacy" className="hover:text-brand-orange">
            {t.footer.privacy}
          </Link>
          <Link href="/terms" className="hover:text-brand-orange">
            {t.footer.terms}
          </Link>
          <span className="text-slate-400">
            © {new Date().getFullYear()} Social Bazar. {t.footer.rights}
          </span>
        </div>
      </div>
    </footer>
  );
}
