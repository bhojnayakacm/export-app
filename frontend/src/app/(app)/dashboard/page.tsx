import type { Metadata } from "next";
import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { getMe } from "@/features/auth/queries";
import { FadeIn } from "@/components/motion/primitives";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { titleCaseEnum } from "@/lib/format";

export const metadata: Metadata = {
  title: "Dashboard",
};

const STATUS_VARIANTS: Record<
  string,
  React.ComponentProps<typeof Badge>["variant"]
> = {
  PENDING: "secondary",
  APPROVED: "default",
  REJECTED: "destructive",
};

export default async function DashboardPage() {
  const me = await getMe();
  const organization = me.organization;
  const user = me.user;
  const status = organization?.status ?? "PENDING";

  return (
    <main className="mx-auto w-full max-w-6xl flex-1 px-6 py-10">
      {status === "PENDING" && (
        <div className="mb-6 rounded-lg border border-amber-600/25 bg-amber-500/10 px-4 py-3 text-sm text-amber-800 dark:border-amber-400/20 dark:text-amber-300">
          <span className="font-medium">Application under review.</span> You can
          already browse the catalog — pricing and ordering unlock once our team
          approves your company.
        </div>
      )}
      {status === "REJECTED" && (
        <div className="border-destructive/25 bg-destructive/10 text-destructive mb-6 rounded-lg border px-4 py-3 text-sm">
          <span className="font-medium">Application declined.</span> Contact
          support if you believe this is an error.
        </div>
      )}

      <FadeIn>
        <Card className="max-w-xl">
          <CardHeader>
            <CardTitle>{organization?.name}</CardTitle>
            <CardDescription>
              Signed in as {user?.email} ·{" "}
              {user?.role === "ORG_ADMIN"
                ? "Organization admin"
                : "Purchasing agent"}
            </CardDescription>
          </CardHeader>
          <CardContent className="flex items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <Badge variant={STATUS_VARIANTS[status] ?? "secondary"}>
                {titleCaseEnum(status)}
              </Badge>
              <span className="text-muted-foreground text-sm">
                Company status
              </span>
            </div>
            <Button
              variant="outline"
              size="sm"
              render={<Link href="/catalog" />}
            >
              Browse catalog
              <ArrowRight data-icon="inline-end" />
            </Button>
          </CardContent>
        </Card>
      </FadeIn>
    </main>
  );
}
