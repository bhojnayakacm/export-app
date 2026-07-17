import type { Metadata } from "next";
import Link from "next/link";
import { redirect } from "next/navigation";
import { getMe } from "@/features/auth/queries";
import { CheckoutClient } from "@/features/orders/components/checkout-client";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { apiAuthed } from "@/lib/server-api";
import type { components } from "@/lib/api-types.gen";

export const metadata: Metadata = {
  title: "Checkout",
};

type PartnerResponse = components["schemas"]["PartnerResponse"];

export default async function CheckoutPage() {
  const me = await getMe();
  if (me.organization?.type === "EXPORTER") {
    redirect("/catalog");
  }
  const approved = me.organization?.status === "APPROVED";

  if (!approved) {
    return (
      <main className="mx-auto w-full max-w-6xl flex-1 px-6 py-10">
        <Card className="mx-auto max-w-lg">
          <CardHeader>
            <CardTitle>Checkout locked</CardTitle>
            <CardDescription>
              Ordering unlocks once our team approves {me.organization?.name}.
              You can keep browsing the catalog in the meantime.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <Button variant="outline" render={<Link href="/catalog" />}>
              Back to catalog
            </Button>
          </CardContent>
        </Card>
      </main>
    );
  }

  const partners = await apiAuthed<PartnerResponse[]>("/api/v1/partners");

  return (
    <main className="mx-auto w-full max-w-6xl flex-1 px-6 py-10">
      <h1 className="mb-8 text-2xl font-semibold tracking-tight">Checkout</h1>
      <CheckoutClient partners={partners} />
    </main>
  );
}
