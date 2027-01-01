"use client";

import { FormEvent, useState } from "react";

export type AuthUser = {
  id: number;
  email: string;
  role: string;
};

type AuthScreenProps = {
  onAuthenticated: (user: AuthUser) => void;
};

export default function AuthScreen({
  onAuthenticated,
}: AuthScreenProps) {
  const [mode, setMode] = useState<"login" | "register">("login");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    setBusy(true);
    setError("");

    try {
      const response = await fetch(
        mode === "login"
          ? "/api/auth/login"
          : "/api/auth/register",
        {
          method: "POST",
          credentials: "same-origin",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            email: email.trim(),
            password,
          }),
        }
      );

      const result = await response.json();

      if (!response.ok) {
        throw new Error(
          result.message || "Authentication failed. Please try again."
        );
      }

      if (!result.user) {
        throw new Error("The server returned an invalid account response.");
      }

      setPassword("");
      onAuthenticated(result.user as AuthUser);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Unable to connect to the authentication service."
      );
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center bg-[#f7f8fc] px-5 py-10 text-slate-900">
      <div className="grid w-full max-w-5xl overflow-hidden rounded-3xl border border-slate-200 bg-white shadow-xl md:grid-cols-2">
        <section className="flex flex-col justify-between bg-indigo-700 p-8 text-white md:p-12">
          <div>
            <div className="flex items-center gap-2 text-2xl font-bold">
              <span className="rounded-xl bg-white px-3 py-2 text-indigo-700">
                J
              </span>
              JobBridge <span className="text-indigo-200">AI</span>
            </div>

            <p className="mt-3 text-xs font-semibold tracking-[0.2em] text-indigo-200">
              YOUR PERSONAL CAREER HUB
            </p>
          </div>

          <div className="my-12">
            <p className="text-sm font-semibold text-indigo-200">
              YOUR NEXT CHAPTER STARTS HERE
            </p>

            <h1 className="mt-4 text-4xl font-bold leading-tight md:text-5xl">
              Turn your job search into a journey.
            </h1>

            <p className="mt-5 max-w-sm leading-7 text-indigo-100">
              Discover opportunities, save jobs that matter and keep every
              application organised in one place.
            </p>
          </div>

          <p className="text-xs text-indigo-200">
            Discover. Organise. Grow.
          </p>
        </section>

        <section className="p-7 md:p-12">
          <div className="mb-8">
            <p className="text-sm font-semibold text-indigo-600">
              {mode === "login" ? "WELCOME BACK" : "GET STARTED"}
            </p>

            <h2 className="mt-2 text-3xl font-bold">
              {mode === "login" ? "Sign in to JobBridge" : "Create your account"}
            </h2>

            <p className="mt-3 text-sm leading-6 text-slate-500">
              {mode === "login"
                ? "Continue organising your opportunities and applications."
                : "Create your personal space to manage your job search."}
            </p>
          </div>

          <div className="mb-7 grid grid-cols-2 rounded-xl bg-slate-100 p-1">
            <button
              type="button"
              onClick={() => {
                setMode("login");
                setError("");
              }}
              className={`rounded-lg px-4 py-2.5 text-sm font-semibold transition ${
                mode === "login"
                  ? "bg-white text-indigo-700 shadow-sm"
                  : "text-slate-500 hover:text-slate-800"
              }`}
            >
              Sign in
            </button>

            <button
              type="button"
              onClick={() => {
                setMode("register");
                setError("");
              }}
              className={`rounded-lg px-4 py-2.5 text-sm font-semibold transition ${
                mode === "register"
                  ? "bg-white text-indigo-700 shadow-sm"
                  : "text-slate-500 hover:text-slate-800"
              }`}
            >
              Register
            </button>
          </div>

          <form onSubmit={handleSubmit} className="space-y-5">
            <div>
              <label
                htmlFor="auth-email"
                className="mb-2 block text-sm font-semibold text-slate-700"
              >
                Email address
              </label>

              <input
                id="auth-email"
                type="email"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="you@example.com"
                autoComplete="email"
                maxLength={254}
                required
                className="w-full rounded-xl border border-slate-200 px-4 py-3 text-sm outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
              />
            </div>

            <div>
              <label
                htmlFor="auth-password"
                className="mb-2 block text-sm font-semibold text-slate-700"
              >
                Password
              </label>

              <input
                id="auth-password"
                type="password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                placeholder={
                  mode === "register"
                    ? "At least 12 characters"
                    : "Enter your password"
                }
                autoComplete={
                  mode === "login" ? "current-password" : "new-password"
                }
                minLength={mode === "register" ? 12 : undefined}
                maxLength={72}
                required
                className="w-full rounded-xl border border-slate-200 px-4 py-3 text-sm outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
              />

              {mode === "register" && (
                <p className="mt-2 text-xs text-slate-400">
                  Use at least 12 characters. Maximum 72 characters.
                </p>
              )}
            </div>

            {error && (
              <div
                role="alert"
                className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
              >
                {error}
              </div>
            )}

            <button
              type="submit"
              disabled={busy}
              className="w-full rounded-xl bg-indigo-600 px-4 py-3.5 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {busy
                ? "Please wait..."
                : mode === "login"
                  ? "Sign in"
                  : "Create account"}
            </button>
          </form>

          <p className="mt-7 text-center text-xs leading-5 text-slate-400">
            Your account is protected with encrypted password storage and
            secure session handling.
          </p>
        </section>
      </div>
    </main>
  );
}