import Link from "next/link";
import { logout } from "@/features/auth/actions";
import type { MeResponse } from "@/features/auth/queries";
import { CartButton } from "@/features/cart/components/cart-sheet";
import { NavLinks, type NavItem } from "@/components/nav-links";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { ORG_TYPE_LABELS } from "@/lib/format";

export function AppHeader({
  me,
  organizationType,
}: {
  me: MeResponse;
  organizationType: string;
}) {
  const isExporter = organizationType === "EXPORTER";
  const items: NavItem[] = [
    { href: "/dashboard", label: "Overview" },
    { href: "/catalog", label: "Catalog" },
    ...(organizationType === "DELIVERY_PARTNER"
      ? [
          { href: "/dashboard/orders", label: "Orders" },
          { href: "/dashboard/statement", label: "LC Statement" },
        ]
      : []),
    ...(isExporter
      ? [
          { href: "/dashboard/approvals", label: "Approvals" },
          { href: "/dashboard/finances", label: "Finances" },
        ]
      : []),
  ];

  return (
    <header className="bg-background/95 sticky top-0 z-40 border-b backdrop-blur">
      <div className="mx-auto flex h-14 w-full max-w-6xl items-center justify-between gap-4 px-6">
        <div className="flex items-center gap-4">
          <Link href="/dashboard" className="flex items-center gap-2.5">
            <span className="text-sm font-semibold tracking-tight">
              ExportApp
            </span>
            <Badge variant="outline">
              {ORG_TYPE_LABELS[me.organization?.type ?? ""] ??
                me.organization?.type}
            </Badge>
          </Link>
          <NavLinks items={items} />
        </div>
        <div className="flex items-center gap-3">
          {!isExporter && <CartButton />}
          <span className="text-muted-foreground hidden text-sm sm:inline">
            {me.user?.firstName} {me.user?.lastName}
          </span>
          <form action={logout}>
            <Button type="submit" variant="ghost" size="sm">
              Sign out
            </Button>
          </form>
        </div>
      </div>
    </header>
  );
}
