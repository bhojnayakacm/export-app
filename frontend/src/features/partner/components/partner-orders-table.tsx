"use client";

import { useRef, useState, useTransition } from "react";
import { useVirtualizer } from "@tanstack/react-virtual";
import { Check, Inbox, Truck, X } from "lucide-react";
import { toast } from "sonner";
import {
  updatePartnerOrderStatus,
  type PartnerOrderAction,
} from "@/features/partner/actions";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Empty,
  EmptyDescription,
  EmptyHeader,
  EmptyMedia,
  EmptyTitle,
} from "@/components/ui/empty";
import { Spinner } from "@/components/ui/spinner";
import { formatCents, formatDate } from "@/lib/format";
import type { components } from "@/lib/api-types.gen";

type PartnerOrderSummary = components["schemas"]["PartnerOrderSummary"];

const GRID_COLUMNS =
  "grid grid-cols-[minmax(140px,1.1fr)_minmax(150px,1.4fr)_60px_110px_130px_230px] items-center gap-3 px-4";

const STATUS_META: Record<
  string,
  {
    label: string;
    variant: React.ComponentProps<typeof Badge>["variant"];
    className?: string;
  }
> = {
  PENDING_PARTNER_APPROVAL: { label: "Pending approval", variant: "secondary" },
  IN_TRANSIT: { label: "In transit", variant: "default" },
  DELIVERED: {
    label: "Delivered",
    variant: "outline",
    className: "border-emerald-600/30 text-emerald-600 dark:text-emerald-400",
  },
  REJECTED_BY_PARTNER: { label: "Rejected", variant: "destructive" },
};

/**
 * Virtualized fulfilment queue with optimistic transitions: the row's status
 * flips immediately, then reconciles with (or reverts to) the server state.
 * Fixed row heights and fixed-width action slots keep the table shift-free.
 */
export function PartnerOrdersTable({
  initialItems,
}: {
  initialItems: PartnerOrderSummary[];
}) {
  const [items, setItems] = useState(initialItems);
  const [pendingId, setPendingId] = useState<string | null>(null);
  const [, startTransition] = useTransition();
  const parentRef = useRef<HTMLDivElement>(null);

  const virtualizer = useVirtualizer({
    count: items.length,
    getScrollElement: () => parentRef.current,
    estimateSize: () => 64,
    overscan: 8,
  });

  const transition = (
    order: PartnerOrderSummary,
    target: PartnerOrderAction,
  ) => {
    if (!order.id) {
      return;
    }
    const id = order.id;
    const previousStatus = order.status;

    // Optimistic flip; the server result reconciles or reverts it.
    setItems((current) =>
      current.map((row) => (row.id === id ? { ...row, status: target } : row)),
    );
    setPendingId(id);
    toast.info(
      target === "IN_TRANSIT"
        ? "Accepting order…"
        : target === "DELIVERED"
          ? "Marking delivered…"
          : "Rejecting order…",
    );

    startTransition(async () => {
      const result = await updatePartnerOrderStatus(id, target);
      setPendingId(null);
      if (result.status === "success") {
        setItems((current) =>
          current.map((row) => (row.id === id ? result.order : row)),
        );
        toast.success(
          target === "REJECTED_BY_PARTNER"
            ? "Order rejected — the margin was reversed on your LC statement."
            : target === "IN_TRANSIT"
              ? "Order accepted — now in transit."
              : "Order marked as delivered.",
        );
      } else {
        setItems((current) =>
          current.map((row) =>
            row.id === id ? { ...row, status: previousStatus } : row,
          ),
        );
        toast.error(result.message);
      }
    });
  };

  if (items.length === 0) {
    return (
      <Empty className="border">
        <EmptyHeader>
          <EmptyMedia variant="icon">
            <Inbox />
          </EmptyMedia>
          <EmptyTitle>No orders yet</EmptyTitle>
          <EmptyDescription>
            Orders routed to your hub by nearby fabricators will appear here.
          </EmptyDescription>
        </EmptyHeader>
      </Empty>
    );
  }

  return (
    <div className="overflow-hidden rounded-xl border">
      <div
        className={`${GRID_COLUMNS} bg-muted/50 text-muted-foreground flex h-10 border-b text-xs font-medium`}
      >
        <span>Order</span>
        <span>Buyer</span>
        <span>Items</span>
        <span>Total</span>
        <span>Status</span>
        <span className="text-right">Actions</span>
      </div>
      <div ref={parentRef} className="max-h-[560px] overflow-y-auto">
        <div
          className="relative w-full"
          style={{ height: virtualizer.getTotalSize() }}
        >
          {virtualizer.getVirtualItems().map((virtualRow) => {
            const order = items[virtualRow.index];
            const busy = pendingId === order.id;
            const meta = STATUS_META[order.status ?? ""] ?? {
              label: order.status ?? "",
              variant: "secondary" as const,
            };
            return (
              <div
                key={order.id}
                className={`${GRID_COLUMNS} absolute top-0 left-0 h-16 w-full border-b`}
                style={{ transform: `translateY(${virtualRow.start}px)` }}
              >
                <div className="min-w-0">
                  <p className="truncate font-mono text-xs font-medium">
                    {(order.id ?? "").slice(0, 8)}
                  </p>
                  <p className="text-muted-foreground text-xs">
                    {formatDate(order.createdAt)}
                  </p>
                </div>
                <span className="truncate text-sm">{order.buyerName}</span>
                <span className="text-muted-foreground text-sm tabular-nums">
                  {order.itemCount ?? 0}
                </span>
                <span className="text-sm font-medium tabular-nums">
                  {formatCents(order.totalCents, order.currency)}
                </span>
                <div>
                  <Badge variant={meta.variant} className={meta.className}>
                    {meta.label}
                  </Badge>
                </div>
                <div className="flex justify-end gap-2">
                  {order.status === "PENDING_PARTNER_APPROVAL" && (
                    <>
                      <Button
                        size="sm"
                        variant="outline"
                        className="w-[84px]"
                        disabled={busy}
                        onClick={() => transition(order, "REJECTED_BY_PARTNER")}
                      >
                        {busy ? <Spinner /> : <X />}
                        Reject
                      </Button>
                      <Button
                        size="sm"
                        className="w-[96px]"
                        disabled={busy}
                        onClick={() => transition(order, "IN_TRANSIT")}
                      >
                        {busy ? <Spinner /> : <Check />}
                        Accept
                      </Button>
                    </>
                  )}
                  {order.status === "IN_TRANSIT" && (
                    <Button
                      size="sm"
                      variant="outline"
                      className="w-[150px]"
                      disabled={busy}
                      onClick={() => transition(order, "DELIVERED")}
                    >
                      {busy ? <Spinner /> : <Truck />}
                      Mark delivered
                    </Button>
                  )}
                  {(order.status === "DELIVERED" ||
                    order.status === "REJECTED_BY_PARTNER") && (
                    <span className="text-muted-foreground pr-1 text-xs">
                      —
                    </span>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
