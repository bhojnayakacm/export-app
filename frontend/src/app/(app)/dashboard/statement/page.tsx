import type { Metadata } from "next";
import { redirect } from "next/navigation";
import { FadeIn } from "@/components/motion/primitives";
import { Badge } from "@/components/ui/badge";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { formatCents, formatDate } from "@/lib/format";
import { apiAuthed } from "@/lib/server-api";
import { getSession } from "@/lib/session";
import { cn } from "@/lib/utils";
import type { components } from "@/lib/api-types.gen";

export const metadata: Metadata = {
  title: "LC Statement",
};

type PartnerLedgerResponse = components["schemas"]["PartnerLedgerResponse"];

const KIND_LABELS: Record<string, string> = {
  MARGIN_CREDIT: "Margin earned",
  MARGIN_REVERSAL: "Margin reversed",
  SETTLEMENT: "Settlement",
};

export default async function StatementPage() {
  const session = await getSession();
  if (!session) {
    redirect("/login");
  }
  if (session.organizationType !== "DELIVERY_PARTNER") {
    redirect("/dashboard");
  }

  const ledger = await apiAuthed<PartnerLedgerResponse>(
    "/api/v1/partner/ledger",
  );
  const entries = ledger.entries ?? [];

  return (
    <main className="mx-auto w-full max-w-5xl flex-1 px-6 py-10">
      <h1 className="mb-6 text-2xl font-semibold tracking-tight">
        LC statement
      </h1>

      <FadeIn>
        <Card className="mb-8 max-w-sm">
          <CardHeader>
            <CardDescription>Outstanding LC balance</CardDescription>
            <CardTitle className="text-3xl tabular-nums">
              {ledger.currency
                ? formatCents(ledger.balanceCents, ledger.currency)
                : "—"}
            </CardTitle>
            <CardDescription>
              {entries.length} entries · margins credit your balance, reversals
              and settlements debit it.
            </CardDescription>
          </CardHeader>
        </Card>
      </FadeIn>

      <div className="overflow-hidden rounded-xl border">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead className="w-[120px]">Date</TableHead>
              <TableHead>Entry</TableHead>
              <TableHead className="w-[130px] text-right">Amount</TableHead>
              <TableHead className="w-[140px] text-right">Balance</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {entries.length === 0 && (
              <TableRow>
                <TableCell
                  colSpan={4}
                  className="text-muted-foreground py-10 text-center text-sm"
                >
                  No ledger activity yet — margins appear here as buyers order
                  through your hub.
                </TableCell>
              </TableRow>
            )}
            {entries.map((entry) => {
              const credit = entry.entryType === "CREDIT";
              return (
                <TableRow key={entry.id}>
                  <TableCell className="text-muted-foreground text-xs">
                    {formatDate(entry.createdAt)}
                  </TableCell>
                  <TableCell>
                    <div className="flex flex-wrap items-center gap-2">
                      <Badge variant={credit ? "outline" : "secondary"}>
                        {KIND_LABELS[entry.entryKind ?? ""] ?? entry.entryKind}
                      </Badge>
                      <span className="text-muted-foreground max-w-md truncate text-xs">
                        {entry.description}
                        {entry.referenceNote ? ` · ${entry.referenceNote}` : ""}
                      </span>
                    </div>
                  </TableCell>
                  <TableCell
                    className={cn(
                      "text-right font-medium tabular-nums",
                      credit && "text-emerald-600 dark:text-emerald-400",
                    )}
                  >
                    {credit ? "+" : "−"}
                    {formatCents(entry.amountCents, entry.currency)}
                  </TableCell>
                  <TableCell className="text-muted-foreground text-right tabular-nums">
                    {formatCents(entry.balanceSnapshotCents, entry.currency)}
                  </TableCell>
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
      </div>
    </main>
  );
}
