export const ORG_TYPE_LABELS: Record<string, string> = {
  EXPORTER: "Exporter",
  STANDARD_FABRICATOR: "Standard fabricator",
  DELIVERY_PARTNER: "Delivery partner",
};

/** "POLISHED" → "Polished", "PENDING" → "Pending". */
export function titleCaseEnum(value?: string): string {
  if (!value) {
    return "";
  }
  return (value.charAt(0) + value.slice(1).toLowerCase()).replaceAll("_", " ");
}

const dateFormatter = new Intl.DateTimeFormat("en-GB", {
  dateStyle: "medium",
  timeZone: "UTC",
});

/** Deterministic date rendering (fixed locale/zone — SSR-safe). */
export function formatDate(iso?: string): string {
  return iso ? dateFormatter.format(new Date(iso)) : "—";
}

/** Integer minor units + ISO-4217 code → localized money string. */
export function formatCents(amountCents?: number, currency?: string): string {
  if (amountCents == null || !currency) {
    return "";
  }
  return new Intl.NumberFormat("en-US", { style: "currency", currency }).format(
    amountCents / 100,
  );
}
