import "server-only";

import { redirect } from "next/navigation";
import { api, ApiError } from "@/lib/api";
import { getSession } from "@/lib/session";

/**
 * Authenticated API call from Server Components / server actions: attaches the
 * session JWT as a Bearer header and treats a missing/expired session as a
 * sign-out (redirect to /login). Always uncached — tenant data must never leak
 * across requests via the fetch cache.
 */
export async function apiAuthed<T>(
  path: string,
  init?: RequestInit,
): Promise<T> {
  const session = await getSession();
  if (!session) {
    redirect("/login");
  }
  try {
    return await api<T>(path, {
      ...init,
      cache: "no-store",
      headers: {
        ...init?.headers,
        Authorization: `Bearer ${session.token}`,
      },
    });
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      redirect("/login");
    }
    throw error;
  }
}
