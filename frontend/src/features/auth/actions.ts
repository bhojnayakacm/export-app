"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { api, ApiError } from "@/lib/api";
import { SESSION_COOKIE } from "@/lib/session";
import type { components } from "@/lib/api-types.gen";
import {
  loginSchema,
  registerSchema,
  type LoginFormValues,
  type RegisterFormValues,
} from "./schemas";

type RegisterCompanyResponse = components["schemas"]["RegisterCompanyResponse"];
type AuthTokenResponse = components["schemas"]["AuthTokenResponse"];

export type RegisterResult =
  | { status: "success"; organizationId: string }
  | {
      status: "error";
      formError?: string;
      /** Keyed by react-hook-form field path, e.g. "admin.email". */
      fieldErrors?: Record<string, string>;
    };

/** Backend duplicate-field names → form field paths. */
const CONFLICT_FIELD_PATHS: Record<string, string> = {
  email: "admin.email",
  taxNumber: "company.taxNumber",
};

export async function registerCompany(
  input: RegisterFormValues,
): Promise<RegisterResult> {
  const parsed = registerSchema.safeParse(input);
  if (!parsed.success) {
    return {
      status: "error",
      formError: "Please review the highlighted fields.",
    };
  }

  const { confirmPassword: _ignored, ...admin } = parsed.data.admin;
  try {
    const response = await api<RegisterCompanyResponse>(
      "/api/v1/auth/register-company",
      {
        method: "POST",
        body: JSON.stringify({ company: parsed.data.company, admin }),
      },
    );
    return { status: "success", organizationId: response.organizationId ?? "" };
  } catch (error) {
    if (error instanceof ApiError && error.status === 409) {
      const field = error.problem?.field;
      const path =
        typeof field === "string" ? CONFLICT_FIELD_PATHS[field] : undefined;
      if (path) {
        return { status: "error", fieldErrors: { [path]: error.message } };
      }
      return { status: "error", formError: error.message };
    }
    return {
      status: "error",
      formError: "Registration is temporarily unavailable. Please try again.",
    };
  }
}

export type LoginResult = { status: "error"; formError: string };

export async function login(input: LoginFormValues): Promise<LoginResult> {
  const parsed = loginSchema.safeParse(input);
  if (!parsed.success) {
    return { status: "error", formError: "Enter your e-mail and password." };
  }

  let auth: AuthTokenResponse;
  try {
    auth = await api<AuthTokenResponse>("/api/v1/auth/login", {
      method: "POST",
      body: JSON.stringify(parsed.data),
    });
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      return { status: "error", formError: "Invalid e-mail or password." };
    }
    return {
      status: "error",
      formError: "Sign-in is temporarily unavailable. Please try again.",
    };
  }

  const cookieStore = await cookies();
  cookieStore.set(SESSION_COOKIE, auth.accessToken ?? "", {
    httpOnly: true,
    sameSite: "lax",
    secure: process.env.NODE_ENV === "production",
    path: "/",
    maxAge: Number(auth.expiresInSeconds ?? 0),
  });

  // Outside try/catch: redirect() works by throwing.
  redirect("/dashboard");
}

export async function logout(): Promise<void> {
  const cookieStore = await cookies();
  cookieStore.delete(SESSION_COOKIE);
  redirect("/login");
}
