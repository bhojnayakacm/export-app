import type { Metadata } from "next";
import { redirect } from "next/navigation";
import { ApprovalsTable } from "@/features/admin/components/approvals-table";
import { Badge } from "@/components/ui/badge";
import { apiAuthed } from "@/lib/server-api";
import { getSession } from "@/lib/session";
import type { components } from "@/lib/api-types.gen";

export const metadata: Metadata = {
  title: "Approvals",
};

type OrganizationAdminItem = components["schemas"]["OrganizationAdminItem"];

export default async function ApprovalsPage() {
  const session = await getSession();
  if (!session) {
    redirect("/login");
  }
  if (session.organizationType !== "EXPORTER") {
    redirect("/dashboard");
  }

  const pending = await apiAuthed<OrganizationAdminItem[]>(
    "/api/v1/admin/organizations?status=PENDING",
  );

  return (
    <main className="mx-auto w-full max-w-6xl flex-1 px-6 py-10">
      <div className="mb-6 flex items-center gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Approvals</h1>
        <Badge variant="secondary">{pending.length} pending</Badge>
      </div>
      <p className="text-muted-foreground mb-6 max-w-2xl text-sm">
        Review registered companies before they can see pricing and place
        orders. Approvals take effect immediately — no re-login required on
        their side.
      </p>
      <ApprovalsTable initialItems={pending} />
    </main>
  );
}
