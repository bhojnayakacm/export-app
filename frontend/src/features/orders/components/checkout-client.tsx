"use client";

import { useState, useTransition } from "react";
import Link from "next/link";
import { m } from "motion/react";
import { ArrowRight, CircleCheck, ShoppingCart } from "lucide-react";
import { useCart } from "@/features/cart/cart-context";
import { placeOrder } from "@/features/orders/actions";
import { PartnerPicker } from "@/features/orders/components/partner-picker";
import { FadeIn } from "@/components/motion/primitives";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import {
  Empty,
  EmptyDescription,
  EmptyHeader,
  EmptyMedia,
  EmptyTitle,
} from "@/components/ui/empty";
import { Separator } from "@/components/ui/separator";
import { Skeleton } from "@/components/ui/skeleton";
import { Spinner } from "@/components/ui/spinner";
import { formatCents } from "@/lib/format";
import type { components } from "@/lib/api-types.gen";

type PartnerResponse = components["schemas"]["PartnerResponse"];
type OrderResponse = components["schemas"]["OrderResponse"];

export function CheckoutClient({ partners }: { partners: PartnerResponse[] }) {
  const cart = useCart();
  const [selectedPartnerId, setSelectedPartnerId] = useState<string | null>(
    null,
  );
  const [confirmed, setConfirmed] = useState<OrderResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [isPending, startTransition] = useTransition();

  if (confirmed) {
    return <OrderConfirmed order={confirmed} />;
  }

  if (!cart.hydrated) {
    // Mirror the final two-column layout so hydration is shift-free.
    return (
      <div className="grid items-start gap-8 lg:grid-cols-[1fr_400px]">
        <Skeleton className="h-96 w-full" />
        <Skeleton className="h-64 w-full" />
      </div>
    );
  }

  if (cart.lines.length === 0) {
    return (
      <Empty className="border">
        <EmptyHeader>
          <EmptyMedia variant="icon">
            <ShoppingCart />
          </EmptyMedia>
          <EmptyTitle>Nothing to check out</EmptyTitle>
          <EmptyDescription>
            Add slab variants from the catalog first.
          </EmptyDescription>
        </EmptyHeader>
        <Button render={<Link href="/catalog" />}>Browse catalog</Button>
      </Empty>
    );
  }

  const submit = () => {
    if (!selectedPartnerId) {
      return;
    }
    setError(null);
    startTransition(async () => {
      const result = await placeOrder({
        deliveryPartnerId: selectedPartnerId,
        items: cart.lines.map((line) => ({
          variantId: line.variantId,
          quantity: line.quantity,
        })),
      });
      if (result.status === "success") {
        cart.clear();
        setConfirmed(result.order);
      } else {
        setError(result.message);
      }
    });
  };

  return (
    <div className="grid items-start gap-8 lg:grid-cols-[1fr_400px]">
      <section>
        <h2 className="mb-1 text-sm font-semibold">Delivery partner</h2>
        <p className="text-muted-foreground mb-4 text-sm">
          Choose the local serving fabricator who will receive your material and
          handle the final mile.
        </p>
        <PartnerPicker
          partners={partners}
          selectedId={selectedPartnerId}
          onSelect={setSelectedPartnerId}
        />
        <p
          role="alert"
          aria-live="polite"
          className="text-destructive mt-4 min-h-5 text-sm"
        >
          {error}
        </p>
        <Button
          className="mt-2 w-full sm:w-auto"
          disabled={!selectedPartnerId || isPending}
          onClick={submit}
        >
          {isPending && <Spinner data-icon="inline-start" />}
          {isPending ? "Placing order…" : "Place order"}
        </Button>
      </section>

      <aside>
        <Card>
          <CardHeader>
            <CardTitle>Order summary</CardTitle>
          </CardHeader>
          <CardContent>
            <ul className="space-y-3">
              {cart.lines.map((line) => (
                <li
                  key={line.variantId}
                  className="flex items-start justify-between gap-3 text-sm"
                >
                  <div className="min-w-0">
                    <p className="truncate font-medium">{line.productName}</p>
                    <p className="text-muted-foreground text-xs">
                      {line.specLabel} · ×{line.quantity}
                    </p>
                  </div>
                  <span className="shrink-0 tabular-nums">
                    {formatCents(
                      line.priceCents * line.quantity,
                      line.currency,
                    )}
                  </span>
                </li>
              ))}
            </ul>
            <Separator className="my-4" />
            <div className="flex items-center justify-between text-sm font-semibold">
              <span>Total</span>
              <span className="tabular-nums">
                {formatCents(cart.totalCents, cart.currency ?? undefined)}
              </span>
            </div>
            <p className="text-muted-foreground mt-2 text-xs">
              Prices are re-confirmed and frozen when the order is placed.
            </p>
          </CardContent>
        </Card>
      </aside>
    </div>
  );
}

/** Post-checkout confirmation — compositor-only entrances (opacity/transform). */
function OrderConfirmed({ order }: { order: OrderResponse }) {
  return (
    <div className="mx-auto flex max-w-md flex-col items-center py-14 text-center">
      <m.div
        initial={{ opacity: 0, scale: 0.85 }}
        animate={{ opacity: 1, scale: 1 }}
        transition={{ duration: 0.4, ease: [0.21, 0.47, 0.32, 0.98] }}
        className="mb-6 flex size-16 items-center justify-center rounded-full bg-emerald-500/10 ring-1 ring-emerald-500/30"
      >
        <CircleCheck className="size-8 text-emerald-600 dark:text-emerald-400" />
      </m.div>
      <FadeIn delay={0.08}>
        <h1 className="text-2xl font-semibold tracking-tight">
          Order confirmed
        </h1>
      </FadeIn>
      <FadeIn delay={0.16}>
        <p className="text-muted-foreground mt-2 text-sm leading-relaxed">
          Reference{" "}
          <span className="text-foreground font-mono text-xs">
            {(order.id ?? "").slice(0, 8)}
          </span>{" "}
          · {formatCents(order.totalCents, order.currency)} ·{" "}
          {order.deliveryPartnerName} will confirm and arrange final-mile
          delivery.
        </p>
      </FadeIn>
      <FadeIn delay={0.24} className="mt-8 flex flex-wrap justify-center gap-3">
        <Button render={<Link href="/catalog" />}>
          Continue browsing
          <ArrowRight data-icon="inline-end" />
        </Button>
        <Button variant="outline" render={<Link href="/dashboard" />}>
          Back to dashboard
        </Button>
      </FadeIn>
    </div>
  );
}
