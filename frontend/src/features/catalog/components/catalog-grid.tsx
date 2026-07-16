"use client";

import { useState, useTransition } from "react";
import Image from "next/image";
import { toast } from "sonner";
import { fetchProductDetail } from "@/features/catalog/actions";
import { StonePlaceholder } from "@/features/catalog/components/stone-placeholder";
import { VariantSheet } from "@/features/catalog/components/variant-sheet";
import { Badge } from "@/components/ui/badge";
import { formatCents } from "@/lib/format";
import type { components } from "@/lib/api-types.gen";

type ProductSummary = components["schemas"]["ProductSummary"];
type ProductDetailResponse = components["schemas"]["ProductDetailResponse"];

export function CatalogGrid({
  items,
  pricingVisible,
}: {
  items: ProductSummary[];
  pricingVisible: boolean;
}) {
  const [open, setOpen] = useState(false);
  const [active, setActive] = useState<ProductSummary | null>(null);
  const [detail, setDetail] = useState<ProductDetailResponse | null>(null);
  const [, startTransition] = useTransition();

  const openProduct = (product: ProductSummary) => {
    if (!product.id) {
      return;
    }
    const id = product.id;
    setActive(product);
    setDetail(null);
    setOpen(true);
    startTransition(async () => {
      const result = await fetchProductDetail(id);
      if (result.status === "success") {
        setDetail(result.detail);
      } else {
        setOpen(false);
        toast.error(result.message);
      }
    });
  };

  return (
    <>
      <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
        {items.map((product) => (
          <button
            key={product.id}
            type="button"
            onClick={() => openProduct(product)}
            className="group focus-visible:ring-ring/50 rounded-xl text-left outline-none focus-visible:ring-3"
          >
            <div className="relative aspect-[4/3] overflow-hidden rounded-xl border">
              {product.baseImageUrl ? (
                <Image
                  src={product.baseImageUrl}
                  alt={product.name ?? "Product"}
                  fill
                  sizes="(max-width: 640px) 100vw, (max-width: 1024px) 50vw, 25vw"
                  className="object-cover transition-transform duration-300 ease-out group-hover:scale-[1.04]"
                />
              ) : (
                <StonePlaceholder seed={product.name ?? ""} />
              )}
            </div>
            <div className="mt-2.5 flex items-start justify-between gap-2">
              <div className="min-w-0">
                <p className="truncate text-sm font-medium">{product.name}</p>
                <p className="text-muted-foreground text-xs">
                  {product.categoryName} · {product.variantCount ?? 0} variants
                </p>
              </div>
              {product.fromPrice ? (
                <p className="shrink-0 text-sm font-medium tabular-nums">
                  from{" "}
                  {formatCents(
                    product.fromPrice.amountCents,
                    product.fromPrice.currency,
                  )}
                </p>
              ) : (
                !pricingVisible && (
                  <Badge variant="secondary" className="shrink-0">
                    Pricing on approval
                  </Badge>
                )
              )}
            </div>
          </button>
        ))}
      </div>

      <VariantSheet
        open={open}
        onOpenChange={setOpen}
        product={active}
        detail={detail}
      />
    </>
  );
}
