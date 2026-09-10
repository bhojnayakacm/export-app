"use client";

import { useState, useTransition } from "react";
import { useRouter } from "next/navigation";
import { toast } from "sonner";
import { settlePartnerLedger } from "@/features/admin/actions";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Field, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Spinner } from "@/components/ui/spinner";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { formatCents, formatDate, titleCaseEnum } from "@/lib/format";
import type { components } from "@/lib/api-types.gen";

type PartnerBalanceResponse = components["schemas"]["PartnerBalanceResponse"];

const STATUS_VARIANTS: Record<
  string,
  React.ComponentProps<typeof Badge>["variant"]
> = {
  PENDING: "secondary",
  APPROVED: "default",
  REJECTED: "destructive",
};

export function FinancesTable({
  partners,
}: {
  partners: PartnerBalanceResponse[];
}) {
  const [settling, setSettling] = useState<PartnerBalanceResponse | null>(null);

  return (
    <>
      <div className="overflow-hidden rounded-xl border">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Delivery partner</TableHead>
              <TableHead className="w-[110px]">Status</TableHead>
              <TableHead className="w-[160px] text-right">
                Outstanding balance
              </TableHead>
              <TableHead className="w-[130px]">Last activity</TableHead>
              <TableHead className="w-[170px] text-right">Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {partners.length === 0 && (
              <TableRow>
                <TableCell
                  colSpan={5}
                  className="text-muted-foreground py-10 text-center text-sm"
                >
                  No delivery partners registered yet.
                </TableCell>
              </TableRow>
            )}
            {partners.map((partner) => (
              <TableRow key={partner.partnerId}>
                <TableCell className="font-medium">
                  {partner.partnerName}
                </TableCell>
                <TableCell>
                  <Badge
                    variant={
                      STATUS_VARIANTS[partner.partnerStatus ?? ""] ??
                      "secondary"
                    }
                  >
                    {titleCaseEnum(partner.partnerStatus)}
                  </Badge>
                </TableCell>
                <TableCell className="text-right font-semibold tabular-nums">
                  {partner.currency
                    ? formatCents(partner.balanceCents, partner.currency)
                    : "—"}
                </TableCell>
                <TableCell className="text-muted-foreground text-xs">
                  {formatDate(partner.lastEntryAt)}
                </TableCell>
                <TableCell className="text-right">
                  <Button
                    size="sm"
                    variant="outline"
                    disabled={(partner.balanceCents ?? 0) <= 0}
                    onClick={() => setSettling(partner)}
                  >
                    Log settlement
                  </Button>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>

      <SettlementDialog partner={settling} onClose={() => setSettling(null)} />
    </>
  );
}

function SettlementDialog({
  partner,
  onClose,
}: {
  partner: PartnerBalanceResponse | null;
  onClose: () => void;
}) {
  const router = useRouter();
  const [amount, setAmount] = useState("");
  const [reference, setReference] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [isPending, startTransition] = useTransition();

  const balanceCents = partner?.balanceCents ?? 0;
  const amountCents = Math.round(Number.parseFloat(amount || "0") * 100);

  const close = () => {
    setAmount("");
    setReference("");
    setError(null);
    onClose();
  };

  const submit = () => {
    if (!partner?.partnerId) {
      return;
    }
    if (!Number.isFinite(amountCents) || amountCents <= 0) {
      setError("Enter a valid amount.");
      return;
    }
    if (amountCents > balanceCents) {
      setError("Amount exceeds the outstanding balance.");
      return;
    }
    if (!reference.trim()) {
      setError("Enter a payment reference.");
      return;
    }
    setError(null);
    const partnerId = partner.partnerId;
    startTransition(async () => {
      const result = await settlePartnerLedger(
        partnerId,
        amountCents,
        reference,
      );
      if (result.status === "success") {
        toast.success(
          `Settlement recorded — new balance ${formatCents(
            result.entry.balanceSnapshotCents,
            result.entry.currency,
          )}.`,
        );
        close();
        router.refresh();
      } else {
        setError(result.message);
      }
    });
  };

  return (
    <Dialog open={partner !== null} onOpenChange={(open) => !open && close()}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Log settlement payment</DialogTitle>
          <DialogDescription>
            {partner?.partnerName} · outstanding{" "}
            {partner?.currency
              ? formatCents(balanceCents, partner.currency)
              : "—"}
            . Records an immutable DEBIT entry on their LC ledger.
          </DialogDescription>
        </DialogHeader>

        <div className="flex flex-col gap-4">
          <Field>
            <FieldLabel htmlFor="settlement-amount">
              Amount received ({partner?.currency ?? "USD"})
            </FieldLabel>
            <Input
              id="settlement-amount"
              type="number"
              min="0.01"
              step="0.01"
              inputMode="decimal"
              placeholder="e.g. 125.00"
              value={amount}
              onChange={(event) => setAmount(event.target.value)}
            />
          </Field>
          <Field>
            <FieldLabel htmlFor="settlement-reference">
              Payment reference
            </FieldLabel>
            <Input
              id="settlement-reference"
              maxLength={120}
              placeholder="e.g. Bank Transfer Ref 2201"
              value={reference}
              onChange={(event) => setReference(event.target.value)}
            />
          </Field>
          <p
            role="alert"
            aria-live="polite"
            className="text-destructive min-h-5 text-sm"
          >
            {error}
          </p>
        </div>

        <DialogFooter>
          <Button variant="ghost" onClick={close} disabled={isPending}>
            Cancel
          </Button>
          <Button onClick={submit} disabled={isPending} className="w-[170px]">
            {isPending && <Spinner data-icon="inline-start" />}
            {isPending ? "Recording…" : "Record settlement"}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
