import { z } from "zod";

/**
 * Validated public environment. NEXT_PUBLIC_* values are inlined at build time,
 * so each variable must be referenced explicitly (never via dynamic access).
 */
const clientEnvSchema = z.object({
  NEXT_PUBLIC_API_BASE_URL: z.url().default("http://localhost:8080"),
});

export const env = clientEnvSchema.parse({
  NEXT_PUBLIC_API_BASE_URL: process.env.NEXT_PUBLIC_API_BASE_URL,
});
