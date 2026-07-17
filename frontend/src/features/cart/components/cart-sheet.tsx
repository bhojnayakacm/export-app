"use client";

import { useState } from "react";
import Link from "next/link";
import { ArrowRight, Minus, Plus, ShoppingCart, X } from "lucide-react";
import { useCart } from "@/features/cart/cart-context";
import { Button } from "@/components/ui/button";
import {
  Empty,
  EmptyDescription,
  EmptyHeader,
  EmptyMedia,
  EmptyTitle,
} from "@/components/ui/empty";
import { Separator } from "@/components/ui/separator";
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from "@/components/ui/sheet";
import { formatCents } from "@/lib/format";

/** Header trigger: fixed-width count slot so hydration never shifts layout. */
export function CartButton() {
  const { count, hydrated } = useCart();
  const [open, setOpen] = useState(false);

  return (
    <>
      <Button
        variant="outline"
        size="sm"
        aria-label="Open cart"
        onClick={() => setOpen(true)}
      >
        <ShoppingCart />
        <span className="min-w-4 text-center tabular-nums">
          {hydrated ? count : 0}
        </span>
      </Button>
      <CartSheet open={open} onOpenChange={setOpen} />
    </>
  );
}

function CartSheet({
  open,
  onOpenChange,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) {
  const cart = useCart();

  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent side="right" className="flex w-full flex-col sm:max-w-md">
        <SheetHeader>
          <SheetTitle>Your cart</SheetTitle>
          <SheetDescription>
            Prices are confirmed at checkout; your delivery partner arranges the
            final mile.
          </SheetDescription>
        </SheetHeader>

        {cart.lines.length === 0 ? (
          <Empty>
            <EmptyHeader>
              <EmptyMedia variant="icon">
                <ShoppingCart />
              </EmptyMedia>
              <EmptyTitle>Your cart is empty</EmptyTitle>
              <EmptyDescription>
                Browse the catalog and add slab variants to get started.
              </EmptyDescription>
            </EmptyHeader>
            <Button
              variant="outline"
              render={<Link href="/catalog" />}
              onClick={() => onOpenChange(false)}
            >
              Browse catalog
            </Button>
          </Empty>
        ) : (
          <>
            <div className="flex-1 space-y-4 overflow-y-auto px-4">
              {cart.lines.map((line) => (
                <div key={line.variantId} className="flex items-start gap-3">
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-medium">
                      {line.productName}
                    </p>
                    <p className="text-muted-foreground text-xs">
                      {line.specLabel}
                    </p>
                    <div className="mt-2 flex items-center gap-1.5">
                      <Button
                        size="icon-xs"
                        variant="outline"
                        aria-label="Decrease quantity"
                        disabled={line.quantity <= 1}
                        onClick={() =>
                          cart.setQuantity(line.variantId, line.quantity - 1)
                        }
                      >
                        <Minus />
                      </Button>
                      <span className="w-8 text-center text-sm tabular-nums">
                        {line.quantity}
                      </span>
                      <Button
                        size="icon-xs"
                        variant="outline"
                        aria-label="Increase quantity"
                        disabled={line.quantity >= 500}
                        onClick={() =>
                          cart.setQuantity(line.variantId, line.quantity + 1)
                        }
                      >
                        <Plus />
                      </Button>
                    </div>
                  </div>
                  <div className="flex flex-col items-end gap-1.5">
                    <Button
                      size="icon-xs"
                      variant="ghost"
                      aria-label={`Remove ${line.productName}`}
                      onClick={() => cart.remove(line.variantId)}
                    >
                      <X />
                    </Button>
                    <span className="text-sm font-medium tabular-nums">
                      {formatCents(
                        line.priceCents * line.quantity,
                        line.currency,
                      )}
                    </span>
                  </div>
                </div>
              ))}
            </div>

            <div className="border-t px-4 py-4">
              <div className="mb-3 flex items-center justify-between text-sm">
                <span className="text-muted-foreground">Subtotal</span>
                <span className="font-semibold tabular-nums">
                  {formatCents(cart.totalCents, cart.currency ?? undefined)}
                </span>
              </div>
              <Separator className="mb-3" />
              <Button
                className="w-full"
                render={<Link href="/checkout" />}
                onClick={() => onOpenChange(false)}
              >
                Proceed to checkout
                <ArrowRight data-icon="inline-end" />
              </Button>
            </div>
          </>
        )}
      </SheetContent>
    </Sheet>
  );
}
