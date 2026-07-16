"use client";

import { useRef, useState, useTransition } from "react";
import { useVirtualizer } from "@tanstack/react-virtual";
import { Check, Inbox, X } from "lucide-react";
import { toast } from "sonner";
import {
  approveOrganization,
  rejectOrganization,
} from "@/features/admin/actions";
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
import { ORG_TYPE_LABELS } from "@/lib/format";
import type { components } from "@/lib/api-types.gen";

type OrganizationAdminItem = components["schemas"]["OrganizationAdminItem"];

/** Shared column template so header and virtualized rows always align. */
const GRID_COLUMNS =
  "grid grid-cols-[minmax(200px,2fr)_140px_minmax(130px,1fr)_110px_200px] items-center gap-3 px-4";

const dateFormat = new Intl.DateTimeFormat("en-GB", {
  dateStyle: "medium",
  timeZone: "UTC",
});

/**
 * Virtualized approval queue (TanStack Virtual): fixed 64px rows positioned
 * with translateY, so scrolling thousands of applications stays smooth and
 * shift-free. Action buttons have fixed widths — the pending spinner swaps in
 * without moving a pixel.
 */
export function ApprovalsTable({
  initialItems,
}: {
  initialItems: OrganizationAdminItem[];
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

  const decide = (
    item: OrganizationAdminItem,
    action: "approve" | "reject",
  ) => {
    if (!item.id) {
      return;
    }
    const id = item.id;
    setPendingId(id);
    startTransition(async () => {
      const result =
        action === "approve"
          ? await approveOrganization(id)
          : await rejectOrganization(id);
      setPendingId(null);
      if (result.status === "success") {
        setItems((current) => current.filter((row) => row.id !== id));
        toast.success(
          action === "approve"
            ? `${item.name} approved — pricing is now visible to them.`
            : `${item.name} rejected.`,
        );
      } else {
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
          <EmptyTitle>Queue is clear</EmptyTitle>
          <EmptyDescription>
            New company registrations will appear here for review.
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
        <span>Company</span>
        <span>Type</span>
        <span>Tax number</span>
        <span>Registered</span>
        <span className="text-right">Decision</span>
      </div>
      <div ref={parentRef} className="max-h-[560px] overflow-y-auto">
        <div
          className="relative w-full"
          style={{ height: virtualizer.getTotalSize() }}
        >
          {virtualizer.getVirtualItems().map((virtualRow) => {
            const item = items[virtualRow.index];
            const busy = pendingId === item.id;
            return (
              <div
                key={item.id}
                className={`${GRID_COLUMNS} absolute top-0 left-0 h-16 w-full border-b`}
                style={{ transform: `translateY(${virtualRow.start}px)` }}
              >
                <div className="min-w-0">
                  <p className="truncate text-sm font-medium">{item.name}</p>
                  <p className="text-muted-foreground truncate text-xs">
                    License {item.licenseNumber}
                  </p>
                </div>
                <div>
                  <Badge variant="outline">
                    {ORG_TYPE_LABELS[item.type ?? ""] ?? item.type}
                  </Badge>
                </div>
                <span className="text-muted-foreground truncate font-mono text-xs">
                  {item.taxNumber}
                </span>
                <span className="text-muted-foreground text-xs">
                  {item.registeredAt
                    ? dateFormat.format(new Date(item.registeredAt))
                    : "—"}
                </span>
                <div className="flex justify-end gap-2">
                  <Button
                    size="sm"
                    variant="outline"
                    className="w-[88px]"
                    disabled={busy}
                    onClick={() => decide(item, "reject")}
                  >
                    {busy ? <Spinner /> : <X />}
                    Reject
                  </Button>
                  <Button
                    size="sm"
                    className="w-[96px]"
                    disabled={busy}
                    onClick={() => decide(item, "approve")}
                  >
                    {busy ? <Spinner /> : <Check />}
                    Approve
                  </Button>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
