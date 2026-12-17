"use client";

import Link from "next/link";
import { Globe, Download } from "lucide-react";
import { SocialBazarLogo } from "./Logo";
import { useLanguage } from "./LanguageContext";

export function SiteHeader() {
  const { locale, setLocale, t } = useLanguage();

  return (
    <header className="sticky top-0 z-40 border-b border-slate-200/80 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6">
        <Link href="/" className="flex items-center gap-2.5">
          <SocialBazarLogo className="h-8 w-8" />
          <span className="text-base font-bold tracking-tight text-slate-900">
            Social <span className="text-brand-orange">Bazar</span>
          </span>
        </Link>

        <nav className="hidden items-center gap-6 text-sm font-medium text-slate-600 md:flex">
          <Link href="/#features" className="hover:text-brand-orange">
            {t.nav.features}
          </Link>
          <Link href="/#how-it-works" className="hover:text-brand-orange">
            {t.nav.howItWorks}
          </Link>
          <Link href="/delete-account" className="hover:text-brand-teal">
            {t.nav.deleteAccount}
          </Link>
          <Link href="/privacy" className="hover:text-brand-teal">
            {t.nav.privacy}
          </Link>
        </nav>

        <div className="flex items-center gap-2.5">
          <button
            type="button"
            onClick={() => setLocale(locale === "en" ? "bn" : "en")}
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-brand-teal hover:text-brand-teal"
            aria-label="Toggle language"
          >
            <Globe className="h-3.5 w-3.5" />
            <span>{locale === "en" ? "বাংলা" : "EN"}</span>
          </button>

          <Link
            href="/#download"
            className="hidden items-center gap-1.5 rounded-lg bg-brand-orange px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-brand-orange-dark sm:inline-flex"
          >
            <Download className="h-3.5 w-3.5" />
            <span>{t.nav.download}</span>
          </Link>
        </div>
      </div>
    </header>
  );
}
