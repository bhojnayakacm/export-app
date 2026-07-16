import type { Metadata } from "next";
import Link from "next/link";
import { RegistrationForm } from "@/features/auth/components/registration-form";
import { SlabVisual } from "@/features/auth/components/slab-visual";

export const metadata: Metadata = {
  title: "Register your company",
  description:
    "Create a company account to buy quartz, tiles and stone directly from the manufacturer.",
};

export default function RegisterPage() {
  return (
    <main className="grid flex-1 lg:grid-cols-[1.1fr_1fr]">
      <SlabVisual />
      <div className="flex items-center justify-center px-6 py-10 sm:px-10">
        <div className="w-full max-w-md">
          <div className="mb-8 space-y-1.5">
            <h1 className="text-2xl font-semibold tracking-tight">
              Create your company account
            </h1>
            <p className="text-muted-foreground text-sm">
              Buy directly from the manufacturer. Already registered?{" "}
              <Link
                href="/login"
                className="text-foreground font-medium underline underline-offset-4"
              >
                Sign in
              </Link>
            </p>
          </div>
          <RegistrationForm />
        </div>
      </div>
    </main>
  );
}
