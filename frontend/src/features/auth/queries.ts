import "server-only";

import { cache } from "react";
import { apiAuthed } from "@/lib/server-api";
import type { components } from "@/lib/api-types.gen";

export type MeResponse = components["schemas"]["MeResponse"];

/** Current user + organization; deduped per request via React cache(). */
export const getMe = cache(async () =>
  apiAuthed<MeResponse>("/api/v1/auth/me"),
);
