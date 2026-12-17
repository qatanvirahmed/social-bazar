"use client";

import {
  ShieldCheck,
  EyeOff,
  Tags,
  Trophy,
  Download,
  Smartphone,
  Star,
  CheckCircle2,
  ArrowRight,
} from "lucide-react";
import { useLanguage } from "@/components/LanguageContext";

export default function LandingHomePage() {
  const { t } = useLanguage();

  const propsList = [
    {
      key: "unhidden",
      icon: EyeOff,
      accent: "bg-orange-50 text-brand-orange",
      ...t.props.unhidden,
    },
    {
      key: "proofs",
      icon: ShieldCheck,
      accent: "bg-teal-50 text-brand-teal",
      ...t.props.proofs,
    },
    {
      key: "categories",
      icon: Tags,
      accent: "bg-orange-50 text-brand-orange",
      ...t.props.categories,
    },
    {
      key: "gamification",
      icon: Trophy,
      accent: "bg-teal-50 text-brand-teal",
      ...t.props.gamification,
    },
  ];

  return (
    <div>
      {/* Hero Section */}
      <section className="relative overflow-hidden bg-gradient-to-br from-orange-50/70 via-white to-teal-50/70">
        <div className="mx-auto grid max-w-6xl grid-cols-1 items-center gap-12 px-4 py-16 sm:px-6 lg:grid-cols-12 lg:py-24">
          <div className="lg:col-span-7">
            <span className="inline-flex items-center gap-2 rounded-full border border-teal-200 bg-teal-50 px-3 py-1 text-xs font-semibold text-brand-teal">
              <ShieldCheck className="h-3.5 w-3.5" />
              <span>{t.hero.badge}</span>
            </span>

            <h1 className="mt-5 text-4xl font-extrabold tracking-tight text-slate-900 sm:text-5xl lg:leading-[1.12]">
              {t.hero.titleStart}
              <span className="text-brand-orange">{t.hero.titleAccent}</span>
            </h1>

            <p className="mt-5 max-w-xl text-base leading-relaxed text-slate-600 sm:text-lg">
              {t.hero.subtitle}
            </p>

            <div className="mt-8 flex flex-col gap-3 sm:flex-row sm:items-center">
              <a
                href="#download"
                className="inline-flex items-center justify-center gap-2 rounded-xl bg-brand-orange px-6 py-3.5 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-orange-dark"
              >
                <Smartphone className="h-4 w-4" />
                <span>{t.hero.playStoreBtn}</span>
              </a>
              <a
                href="#download"
                className="inline-flex items-center justify-center gap-2 rounded-xl border border-brand-teal bg-white px-6 py-3.5 text-sm font-semibold text-brand-teal transition hover:bg-teal-50"
              >
                <Download className="h-4 w-4" />
                <span>{t.hero.apkBtn}</span>
              </a>
            </div>

            <p className="mt-4 text-xs text-slate-500">{t.hero.trustNote}</p>
          </div>

          {/* Clean Phone Preview Card */}
          <div className="lg:col-span-5">
            <div className="mx-auto max-w-sm rounded-[2rem] border-8 border-slate-900 bg-slate-50 p-4 shadow-2xl">
              <div className="mb-3 flex items-center justify-between px-1">
                <span className="text-xs font-bold text-slate-900">
                  Social <span className="text-brand-orange">Bazar</span>
                </span>
                <span className="rounded-full bg-teal-100 px-2 py-0.5 text-[10px] font-semibold text-brand-teal">
                  L4 · 845 pts
                </span>
              </div>

              <div className="space-y-3">
                <div className="rounded-xl border border-slate-200 bg-white p-3.5 shadow-sm">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="text-sm font-bold text-slate-900">
                        Jamdani Heritage Loom
                      </p>
                      <p className="text-[11px] text-slate-500">
                        Fashion → Women&apos;s Apparel
                      </p>
                    </div>
                    <span className="inline-flex items-center gap-1 rounded-full bg-teal-50 px-2 py-0.5 text-xs font-bold text-brand-teal">
                      <Star className="h-3 w-3 fill-current" />
                      4.86
                    </span>
                  </div>
                  <div className="mt-2.5 flex items-center justify-between border-t border-slate-100 pt-2 text-[11px] text-slate-600">
                    <span className="inline-flex items-center gap-1 text-teal-700">
                      <CheckCircle2 className="h-3.5 w-3.5" />
                      64 verified proofs
                    </span>
                    <span className="rounded bg-slate-100 px-1.5 py-0.5 text-[10px]">
                      #handloom
                    </span>
                  </div>
                </div>

                <div className="rounded-xl border border-orange-200 bg-white p-3.5 shadow-sm">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="text-sm font-bold text-slate-900">
                        Dhaka Gadget Hub
                      </p>
                      <p className="text-[11px] text-slate-500">
                        Electronics → Accessories
                      </p>
                    </div>
                    <span className="inline-flex items-center gap-1 rounded-full bg-orange-50 px-2 py-0.5 text-xs font-bold text-brand-orange">
                      <Star className="h-3 w-3 fill-current" />
                      4.72
                    </span>
                  </div>
                  <div className="mt-2.5 flex items-center justify-between border-t border-slate-100 pt-2 text-[11px] text-slate-600">
                    <span className="inline-flex items-center gap-1 text-teal-700">
                      <CheckCircle2 className="h-3.5 w-3.5" />
                      38 verified proofs
                    </span>
                    <span className="rounded bg-orange-50 px-1.5 py-0.5 text-[10px] font-medium text-brand-orange">
                      Sponsored
                    </span>
                  </div>
                </div>

                <div className="rounded-xl border border-slate-200 bg-white p-3 text-center">
                  <p className="text-[11px] font-semibold text-slate-700">
                    Weighted Scoring: Verified 1.5x · Standard 1.0x
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Value Propositions */}
      <section id="features" className="mx-auto max-w-6xl px-4 py-16 sm:px-6 lg:py-20">
        <div className="mx-auto max-w-2xl text-center">
          <h2 className="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
            {t.propsTitle}
          </h2>
          <p className="mt-3 text-sm leading-relaxed text-slate-600 sm:text-base">
            {t.propsSubtitle}
          </p>
        </div>

        <div className="mt-12 grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {propsList.map((item) => {
            const Icon = item.icon;
            return (
              <div
                key={item.key}
                className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md"
              >
                <div
                  className={`flex h-11 w-11 items-center justify-center rounded-xl ${item.accent}`}
                >
                  <Icon className="h-5 w-5" />
                </div>
                <h3 className="mt-4 text-base font-bold text-slate-900">
                  {item.title}
                </h3>
                <p className="mt-2 text-sm leading-relaxed text-slate-600">
                  {item.body}
                </p>
              </div>
            );
          })}
        </div>
      </section>

      {/* Feature Walkthrough */}
      <section id="how-it-works" className="bg-slate-50 py-16 lg:py-20">
        <div className="mx-auto max-w-6xl px-4 sm:px-6">
          <div className="mx-auto max-w-2xl text-center">
            <h2 className="text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
              {t.walkthroughTitle}
            </h2>
            <p className="mt-3 text-sm text-slate-600 sm:text-base">
              {t.walkthroughSubtitle}
            </p>
          </div>

          <div className="mt-12 grid grid-cols-1 gap-6 md:grid-cols-3">
            {t.steps.map((step) => (
              <div
                key={step.num}
                className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
              >
                <span className="inline-flex h-9 w-9 items-center justify-center rounded-lg bg-brand-teal font-mono text-xs font-bold text-white">
                  {step.num}
                </span>
                <h3 className="mt-4 text-base font-bold text-slate-900">
                  {step.title}
                </h3>
                <p className="mt-2 text-sm leading-relaxed text-slate-600">
                  {step.body}
                </p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Download Banner */}
      <section id="download" className="mx-auto max-w-6xl px-4 py-16 sm:px-6 lg:py-20">
        <div className="rounded-3xl bg-slate-900 px-6 py-12 text-center text-white shadow-xl sm:px-12">
          <h2 className="text-2xl font-bold tracking-tight sm:text-3xl">
            {t.cta.title}
          </h2>
          <p className="mx-auto mt-3 max-w-xl text-sm text-slate-300 sm:text-base">
            {t.cta.body}
          </p>
          <div className="mt-8 flex flex-col items-center justify-center gap-3 sm:flex-row">
            <a
              href="/downloads/social-bazar-latest.apk"
              className="inline-flex items-center gap-2 rounded-xl bg-brand-orange px-6 py-3.5 text-sm font-semibold text-white transition hover:bg-brand-orange-dark"
            >
              <Download className="h-4 w-4" />
              <span>{t.cta.button}</span>
            </a>
            <a
              href="#features"
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-700 px-5 py-3.5 text-sm font-semibold text-slate-200 transition hover:bg-slate-800"
            >
              <span>{t.nav.features}</span>
              <ArrowRight className="h-4 w-4" />
            </a>
          </div>
        </div>
      </section>
    </div>
  );
}
