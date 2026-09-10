import type { Metadata } from "next";
import { redirect } from "next/navigation";
import { FinancesTable } from "@/features/admin/components/finances-table";
import { apiAuthed } from "@/lib/server-api";
import { getSession } from "@/lib/session";
import type { components } from "@/lib/api-types.gen";

export const metadata: Metadata = {
  title: "LC Finances",
};

type PartnerBalanceResponse = components["schemas"]["PartnerBalanceResponse"];

export default async function FinancesPage() {
  const session = await getSession();
  if (!session) {
    redirect("/login");
  }
  if (session.organizationType !== "EXPORTER") {
    redirect("/dashboard");
  }

  const partners = await apiAuthed<PartnerBalanceResponse[]>(
    "/api/v1/admin/ledgers",
  );

  return (
    <main className="mx-auto w-full max-w-6xl flex-1 px-6 py-10">
      <h1 className="mb-2 text-2xl font-semibold tracking-tight">
        LC finances
      </h1>
      <p className="text-muted-foreground mb-6 max-w-2xl text-sm">
        Outstanding Letter-of-Credit balances owed to delivery partners.
        Recording a settlement posts an immutable DEBIT entry to the
        partner&apos;s ledger.
      </p>
      <FinancesTable partners={partners} />
    </main>
  );
}
