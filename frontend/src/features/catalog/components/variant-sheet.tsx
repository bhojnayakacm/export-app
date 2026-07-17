"use client";

import { useMemo } from "react";
import { Plus } from "lucide-react";
import { toast } from "sonner";
import { useCart } from "@/features/cart/cart-context";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from "@/components/ui/sheet";
import { Skeleton } from "@/components/ui/skeleton";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { formatCents, titleCaseEnum } from "@/lib/format";
import type { components } from "@/lib/api-types.gen";

type ProductSummary = components["schemas"]["ProductSummary"];
type ProductDetailResponse = components["schemas"]["ProductDetailResponse"];
type VariantResponse = components["schemas"]["VariantResponse"];

interface VariantSheetProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  product: ProductSummary | null;
  detail: ProductDetailResponse | null;
}

/** Variant matrix grouped by thickness: dimensions (mm + derived inches), finish, price. */
export function VariantSheet({
  open,
  onOpenChange,
  product,
  detail,
}: VariantSheetProps) {
  const cart = useCart();

  const addToCart = (variant: VariantResponse) => {
    if (!variant.id || !product?.id || !variant.price) {
      return;
    }
    const result = cart.add({
      variantId: variant.id,
      productId: product.id,
      productName: product.name ?? "Product",
      specLabel: `${variant.widthMm} × ${variant.heightMm} mm · ${variant.thicknessMm} mm · ${titleCaseEnum(variant.finish)}`,
      priceCents: variant.price.amountCents ?? 0,
      currency: variant.price.currency ?? "USD",
      quantity: 1,
    });
    if (result.ok) {
      toast.success(`${product.name} added to cart`);
    } else {
      toast.error(result.reason);
    }
  };

  const thicknessGroups = useMemo(() => {
    const groups = new Map<number, VariantResponse[]>();
    for (const variant of detail?.variants ?? []) {
      const thickness = variant.thicknessMm ?? 0;
      const group = groups.get(thickness) ?? [];
      group.push(variant);
      groups.set(thickness, group);
    }
    return [...groups.entries()].sort(([a], [b]) => a - b);
  }, [detail]);

  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent side="right" className="w-full overflow-y-auto sm:max-w-xl">
        <SheetHeader>
          <SheetTitle>{product?.name}</SheetTitle>
          <SheetDescription>
            {product?.categoryName} · {product?.variantCount ?? 0} variants
            {detail && !detail.pricingVisible
              ? " · pricing unlocks after approval"
              : ""}
          </SheetDescription>
        </SheetHeader>

        <div className="flex flex-col gap-6 px-4 pb-6">
          {!detail ? (
            // Skeletons mirror the final layout so the swap is shift-free.
            <div className="flex flex-col gap-3">
              <Skeleton className="h-5 w-32" />
              <Skeleton className="h-10 w-full" />
              <Skeleton className="h-10 w-full" />
              <Skeleton className="h-10 w-full" />
            </div>
          ) : (
            thicknessGroups.map(([thickness, variants]) => (
              <section key={thickness}>
                <h3 className="mb-2 text-sm font-semibold tracking-tight">
                  {thickness} mm thickness
                </h3>
                <div className="overflow-hidden rounded-lg border">
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>Dimensions</TableHead>
                        <TableHead>Finish</TableHead>
                        <TableHead className="text-right">Base price</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {variants.map((variant) => (
                        <TableRow key={variant.id}>
                          <TableCell>
                            <span className="font-medium">
                              {variant.widthMm} × {variant.heightMm} mm
                            </span>
                            <span className="text-muted-foreground block text-xs">
                              {variant.widthInches}&Prime; ×{" "}
                              {variant.heightInches}&Prime;
                            </span>
                          </TableCell>
                          <TableCell>
                            <Badge variant="outline">
                              {titleCaseEnum(variant.finish)}
                            </Badge>
                          </TableCell>
                          <TableCell className="text-right">
                            {variant.price ? (
                              <span className="inline-flex items-center justify-end gap-2">
                                <span className="font-medium tabular-nums">
                                  {formatCents(
                                    variant.price.amountCents,
                                    variant.price.currency,
                                  )}
                                </span>
                                <Button
                                  size="icon-sm"
                                  variant="outline"
                                  aria-label={`Add ${product?.name} ${variant.widthMm} × ${variant.heightMm} mm to cart`}
                                  onClick={() => addToCart(variant)}
                                >
                                  <Plus />
                                </Button>
                              </span>
                            ) : (
                              <Badge variant="secondary">
                                Pending approval for pricing
                              </Badge>
                            )}
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </div>
              </section>
            ))
          )}
        </div>
      </SheetContent>
    </Sheet>
  );
}
