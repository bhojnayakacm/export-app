import type { Metadata } from "next";
import Link from "next/link";
import { LoginForm } from "@/features/auth/components/login-form";

export const metadata: Metadata = {
  title: "Sign in",
};

export default function LoginPage() {
  return (
    <main className="flex flex-1 items-center justify-center px-6 py-16">
      <div className="w-full max-w-sm">
        <div className="mb-8 space-y-1.5">
          <h1 className="text-2xl font-semibold tracking-tight">Sign in</h1>
          <p className="text-muted-foreground text-sm">
            New to ExportApp?{" "}
            <Link
              href="/register"
              className="text-foreground font-medium underline underline-offset-4"
            >
              Register your company
            </Link>
          </p>
        </div>
        <LoginForm />
      </div>
    </main>
  );
}
