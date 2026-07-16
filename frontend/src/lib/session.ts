import "server-only";

import { cookies } from "next/headers";

/**
 * The JWT issued by the Spring API, stored in an HTTP-only first-party cookie
 * by the auth server actions. This module only *reads* the payload for UI
 * decisions (who is logged in, when the token lapses); it does not verify the
 * signature — the backend re-validates the token on every API call and is the
 * sole authority.
 */
export const SESSION_COOKIE = "exportapp_session";

export interface Session {
  /** Raw JWT to forward as the Bearer token on API calls. */
  token: string;
  userPublicId: string;
  role: string;
  organizationType: string;
  expiresAt: Date;
}

function decodeJwtPayload(token: string): Record<string, unknown> | null {
  const segments = token.split(".");
  if (segments.length !== 3) {
    return null;
  }
  try {
    return JSON.parse(Buffer.from(segments[1], "base64url").toString("utf8"));
  } catch {
    return null;
  }
}

export async function getSession(): Promise<Session | null> {
  const cookieStore = await cookies();
  const token = cookieStore.get(SESSION_COOKIE)?.value;
  if (!token) {
    return null;
  }
  const payload = decodeJwtPayload(token);
  const expiresAtSeconds = typeof payload?.exp === "number" ? payload.exp : 0;
  if (!payload || expiresAtSeconds * 1000 <= Date.now()) {
    return null;
  }
  return {
    token,
    userPublicId: typeof payload.sub === "string" ? payload.sub : "",
    role: typeof payload.role === "string" ? payload.role : "",
    organizationType:
      typeof payload.org_type === "string" ? payload.org_type : "",
    expiresAt: new Date(expiresAtSeconds * 1000),
  };
}
