"use client";

import { ReactNode, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  LayoutDashboard,
  Store,
  UploadCloud,
  ShieldAlert,
  SlidersHorizontal,
  Sparkles,
  LogOut,
  Menu,
  X,
  Server,
} from "lucide-react";
import { AuthGate, AdminSession } from "./AuthGate";
import { AdminStoreProvider, useAdminStore } from "./AdminStore";
import { SocialBazarLogo } from "./Logo";
import { StatusBadge } from "./StatusBadge";

const NAV_ITEMS = [
  { href: "/", label: "Overview", icon: LayoutDashboard },
  { href: "/pages", label: "Pages & Categories", icon: Store },
  { href: "/bulk-upload", label: "CSV Bulk Upload", icon: UploadCloud },
  { href: "/moderation", label: "Moderation Queue", icon: ShieldAlert, badgeKey: "mod" },
  { href: "/ads-users", label: "Ads & Users", icon: SlidersHorizontal },
  { href: "/phase-2", label: "Phase 2 Roadmap", icon: Sparkles },
];

function ShellFrame({
  session,
  onSignOut,
  children,
}: {
  session: AdminSession;
  onSignOut: () => Promise<void>;
  children: ReactNode;
}) {
  const pathname = usePathname();
  const [mobileOpen, setMobileOpen] = useState(false);
  const { reviews, submissions, disputes } = useAdminStore();

  const pendingModCount =
    reviews.filter((r) => r.status === "pending").length +
    submissions.filter((s) => s.status === "pending").length +
    disputes.filter((d) => d.status === "open").length;

  const sidebarContent = (
    <div className="flex h-full flex-col bg-slate-900 text-slate-100">
      <div className="flex items-center justify-between border-b border-slate-800 px-5 py-4">
        <Link href="/" className="flex items-center gap-2.5">
          <SocialBazarLogo className="h-8 w-8" />
          <div>
            <p className="text-sm font-bold leading-tight text-white">Social Bazar</p>
            <p className="text-[11px] text-teal-400">Admin Console</p>
          </div>
        </Link>
        <button
          type="button"
          className="rounded-md p-1 text-slate-400 hover:bg-slate-800 hover:text-white lg:hidden"
          onClick={() => setMobileOpen(false)}
          aria-label="Close navigation"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      <nav className="flex-1 space-y-1 px-3 py-4">
        {NAV_ITEMS.map((item) => {
          const Icon = item.icon;
          const active =
            item.href === "/" ? pathname === "/" : pathname.startsWith(item.href);
          return (
            <Link
              key={item.href}
              href={item.href}
              onClick={() => setMobileOpen(false)}
              className={`flex items-center justify-between rounded-lg px-3 py-2.5 text-sm font-medium transition ${
                active
                  ? "bg-brand-orange text-white shadow-sm"
                  : "text-slate-300 hover:bg-slate-800 hover:text-white"
              }`}
            >
              <span className="flex items-center gap-2.5">
                <Icon className="h-4 w-4" />
                <span>{item.label}</span>
              </span>
              {item.badgeKey === "mod" && pendingModCount > 0 ? (
                <span
                  className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                    active
                      ? "bg-white/20 text-white"
                      : "bg-brand-teal text-white"
                  }`}
                >
                  {pendingModCount}
                </span>
              ) : null}
            </Link>
          );
        })}
      </nav>

      <div className="border-t border-slate-800 p-4">
        <div className="mb-3 rounded-lg bg-slate-800/80 p-3 text-xs">
          <p className="truncate font-semibold text-white">{session.email}</p>
          <p className="mt-1 text-slate-400">
            Claim: <span className="font-mono text-teal-400">admin==true</span>
          </p>
        </div>
        <button
          type="button"
          onClick={onSignOut}
          className="flex w-full items-center justify-center gap-2 rounded-lg border border-slate-700 px-3 py-2 text-xs font-medium text-slate-300 transition hover:bg-slate-800 hover:text-white"
        >
          <LogOut className="h-3.5 w-3.5" />
          <span>Sign Out</span>
        </button>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-slate-50">
      <aside className="hidden w-64 shrink-0 lg:block">{sidebarContent}</aside>

      {mobileOpen ? (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div className="w-64 shrink-0">{sidebarContent}</div>
          <div
            className="flex-1 bg-slate-900/50"
            onClick={() => setMobileOpen(false)}
          />
        </div>
      ) : null}

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b border-slate-200 bg-white px-4 lg:px-8">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              className="rounded-lg border border-slate-200 p-2 text-slate-600 hover:bg-slate-100 lg:hidden"
              aria-label="Open navigation"
            >
              <Menu className="h-5 w-5" />
            </button>
            <span className="text-sm font-semibold text-slate-800">
              {NAV_ITEMS.find((i) =>
                i.href === "/" ? pathname === "/" : pathname.startsWith(i.href)
              )?.label ?? "Admin Console"}
            </span>
          </div>

          <div className="flex items-center gap-2">
            {session.usingEmulators ? (
              <StatusBadge tone="teal">
                <Server className="h-3 w-3" />
                <span>Emulator</span>
              </StatusBadge>
            ) : null}
            {session.mode === "demo" ? (
              <StatusBadge tone="amber">Demo Preview</StatusBadge>
            ) : (
              <StatusBadge tone="green">Firebase Live</StatusBadge>
            )}
          </div>
        </header>

        <main className="mx-auto w-full max-w-7xl flex-1 p-4 lg:p-8">{children}</main>
      </div>
    </div>
  );
}

export function AdminShell({ children }: { children: ReactNode }) {
  return (
    <AuthGate>
      {(session, onSignOut) => (
        <AdminStoreProvider>
          <ShellFrame session={session} onSignOut={onSignOut}>
            {children}
          </ShellFrame>
        </AdminStoreProvider>
      )}
    </AuthGate>
  );
}
