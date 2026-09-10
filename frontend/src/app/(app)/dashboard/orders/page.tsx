import type { Metadata } from "next";
import { redirect } from "next/navigation";
import { PartnerOrdersTable } from "@/features/partner/components/partner-orders-table";
import { Badge } from "@/components/ui/badge";
import { apiAuthed } from "@/lib/server-api";
import { getSession } from "@/lib/session";
import type { components } from "@/lib/api-types.gen";

export const metadata: Metadata = {
  title: "Orders",
};

type PartnerOrderSummary = components["schemas"]["PartnerOrderSummary"];

export default async function PartnerOrdersPage() {
  const session = await getSession();
  if (!session) {
    redirect("/login");
  }
  if (session.organizationType !== "DELIVERY_PARTNER") {
    redirect("/dashboard");
  }

  const orders = await apiAuthed<PartnerOrderSummary[]>(
    "/api/v1/partner/orders",
  );
  const pendingCount = orders.filter(
    (order) => order.status === "PENDING_PARTNER_APPROVAL",
  ).length;

  return (
    <main className="mx-auto w-full max-w-6xl flex-1 px-6 py-10">
      <div className="mb-2 flex items-center gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">
          Incoming orders
        </h1>
        <Badge variant="secondary">{pendingCount} awaiting decision</Badge>
      </div>
      <p className="text-muted-foreground mb-6 max-w-2xl text-sm">
        Accept orders to start the final-mile leg. Rejecting a pending order
        automatically reverses its margin on your LC statement.
      </p>
      <PartnerOrdersTable initialItems={orders} />
    </main>
  );
}
