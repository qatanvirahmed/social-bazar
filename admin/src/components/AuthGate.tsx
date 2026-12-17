"use client";

import { useEffect, useState, FormEvent, ReactNode } from "react";
import { onAuthStateChanged, signInWithEmailAndPassword, signOut } from "firebase/auth";
import { ShieldCheck, Lock, Server, AlertCircle, LogOut } from "lucide-react";
import {
  getEmulatorModePreference,
  getFirebaseClient,
  isFirebaseConfigured,
  setEmulatorModePreference,
} from "@/lib/firebase";
import { SocialBazarLogo } from "./Logo";

export interface AdminSession {
  email: string;
  mode: "firebase" | "demo";
  usingEmulators: boolean;
}

export function AuthGate({
  children,
}: {
  children: (session: AdminSession, onSignOut: () => Promise<void>) => ReactNode;
}) {
  const [checking, setChecking] = useState(true);
  const [session, setSession] = useState<AdminSession | null>(null);
  const [useEmulators, setUseEmulators] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [authError, setAuthError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const firebaseReady = isFirebaseConfigured();

  useEffect(() => {
    setUseEmulators(getEmulatorModePreference());

    if (!firebaseReady) {
      const demoActive = window.sessionStorage.getItem("sb_admin_demo") === "true";
      if (demoActive) {
        setSession({
          email: "admin@socialbazar.app",
          mode: "demo",
          usingEmulators: getEmulatorModePreference(),
        });
      }
      setChecking(false);
      return;
    }

    const bundle = getFirebaseClient();
    if (!bundle) {
      setChecking(false);
      return;
    }

    const unsubscribe = onAuthStateChanged(bundle.auth, async (user) => {
      if (!user) {
        setSession(null);
        setChecking(false);
        return;
      }

      try {
        // Force token refresh to verify latest Firebase custom claims.
        const tokenResult = await user.getIdTokenResult(true);
        const isAdmin = tokenResult.claims.admin === true;
        if (!isAdmin) {
          await signOut(bundle.auth);
          setSession(null);
          setAuthError("Access denied: this account does not have admin == true custom claim.");
        } else {
          setSession({
            email: user.email ?? "admin@socialbazar.app",
            mode: "firebase",
            usingEmulators: bundle.usingEmulators,
          });
          setAuthError(null);
        }
      } catch {
        setSession(null);
        setAuthError("Failed to verify Firebase custom claims.");
      } finally {
        setChecking(false);
      }
    });

    return () => unsubscribe();
  }, [firebaseReady]);

  const handleToggleEmulator = () => {
    const next = !useEmulators;
    setUseEmulators(next);
    setEmulatorModePreference(next);
    if (firebaseReady) {
      window.location.reload();
    }
  };

  const handleLogin = async (e: FormEvent) => {
    e.preventDefault();
    setAuthError(null);
    setSubmitting(true);

    if (!firebaseReady) {
      setAuthError("Firebase env keys are not configured yet. Use Demo Preview below or add .env.local.");
      setSubmitting(false);
      return;
    }

    try {
      const bundle = getFirebaseClient();
      if (!bundle) throw new Error("Firebase client unavailable");
      await signInWithEmailAndPassword(bundle.auth, email.trim(), password);
    } catch (err) {
      const message = err instanceof Error ? err.message : "Authentication failed.";
      setAuthError(message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleEnterDemo = () => {
    window.sessionStorage.setItem("sb_admin_demo", "true");
    setSession({
      email: "admin@socialbazar.app",
      mode: "demo",
      usingEmulators: useEmulators,
    });
  };

  const handleSignOut = async () => {
    window.sessionStorage.removeItem("sb_admin_demo");
    if (firebaseReady) {
      const bundle = getFirebaseClient();
      if (bundle) {
        await signOut(bundle.auth);
      }
    }
    setSession(null);
  };

  if (checking) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50">
        <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white px-5 py-4 text-sm text-slate-600 shadow-sm">
          <ShieldCheck className="h-5 w-5 animate-pulse text-brand-teal" />
          <span>Verifying admin claim...</span>
        </div>
      </div>
    );
  }

  if (session) {
    return <>{children(session, handleSignOut)}</>;
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-gradient-to-br from-orange-50 via-white to-teal-50 p-4">
      <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-lg">
        <div className="flex items-center gap-3">
          <SocialBazarLogo className="h-10 w-10" />
          <div>
            <h1 className="text-xl font-bold text-slate-900">Social Bazar Admin</h1>
            <p className="text-xs font-medium text-brand-teal">
              Role-Gated Moderation Console
            </p>
          </div>
        </div>

        <div className="mt-6 flex items-center justify-between rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5">
          <div className="flex items-center gap-2 text-xs text-slate-700">
            <Server className="h-4 w-4 text-brand-teal" />
            <span className="font-medium">Firebase Emulator Mode</span>
          </div>
          <button
            type="button"
            role="switch"
            aria-checked={useEmulators}
            onClick={handleToggleEmulator}
            className={`relative inline-flex h-6 w-11 items-center rounded-full transition ${
              useEmulators ? "bg-brand-teal" : "bg-slate-300"
            }`}
          >
            <span
              className={`inline-block h-4 w-4 transform rounded-full bg-white transition ${
                useEmulators ? "translate-x-6" : "translate-x-1"
              }`}
            />
          </button>
        </div>

        {useEmulators ? (
          <p className="mt-2 text-xs text-teal-700">
            Connected target: Auth :9099, Firestore :8080, Storage :9199, Functions :5001
          </p>
        ) : null}

        <form onSubmit={handleLogin} className="mt-6 space-y-4">
          <div>
            <label className="mb-1.5 block text-xs font-semibold text-slate-700">
              Admin Email
            </label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="admin@socialbazar.app"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 outline-none focus:border-brand-orange focus:ring-2 focus:ring-orange-100"
            />
          </div>
          <div>
            <label className="mb-1.5 block text-xs font-semibold text-slate-700">
              Password
            </label>
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter password"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 outline-none focus:border-brand-orange focus:ring-2 focus:ring-orange-100"
            />
          </div>

          {authError ? (
            <div className="flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-xs text-red-700">
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
              <span>{authError}</span>
            </div>
          ) : null}

          <button
            type="submit"
            disabled={submitting}
            className="flex w-full items-center justify-center gap-2 rounded-lg bg-brand-orange px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-brand-orange-dark disabled:opacity-60"
          >
            <Lock className="h-4 w-4" />
            <span>{submitting ? "Checking Claim..." : "Sign In as Admin"}</span>
          </button>
        </form>

        <div className="mt-5 border-t border-slate-200 pt-5">
          <div className="mb-2 flex items-center justify-between text-xs text-slate-500">
            <span>Custom claim required:</span>
            <code className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-slate-700">
              admin == true
            </code>
          </div>
          {!firebaseReady ? (
            <button
              type="button"
              onClick={handleEnterDemo}
              className="flex w-full items-center justify-center gap-2 rounded-lg border border-brand-teal bg-teal-50 px-4 py-2 text-xs font-semibold text-brand-teal transition hover:bg-teal-100"
            >
              <LogOut className="h-4 w-4 rotate-180" />
              <span>Open Local Preview (Demo Data)</span>
            </button>
          ) : null}
        </div>
      </div>
    </div>
  );
}
