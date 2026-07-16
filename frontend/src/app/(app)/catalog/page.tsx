import type { Metadata } from "next";
import Link from "next/link";
import { PackageSearch } from "lucide-react";
import { CatalogGrid } from "@/features/catalog/components/catalog-grid";
import { FadeIn } from "@/components/motion/primitives";
import { Button } from "@/components/ui/button";
import {
  Empty,
  EmptyDescription,
  EmptyHeader,
  EmptyMedia,
  EmptyTitle,
} from "@/components/ui/empty";
import { apiAuthed } from "@/lib/server-api";
import { cn } from "@/lib/utils";
import type { components } from "@/lib/api-types.gen";

export const metadata: Metadata = {
  title: "Catalog",
};

type CategoryResponse = components["schemas"]["CategoryResponse"];
type ProductListResponse = components["schemas"]["ProductListResponse"];

const PAGE_SIZE = 24;

function catalogHref(categoryId?: string, page = 0) {
  const params = new URLSearchParams();
  if (categoryId) {
    params.set("category", categoryId);
  }
  if (page > 0) {
    params.set("page", String(page));
  }
  const query = params.toString();
  return query ? `/catalog?${query}` : "/catalog";
}

export default async function CatalogPage({
  searchParams,
}: {
  searchParams: Promise<{ category?: string; page?: string }>;
}) {
  const params = await searchParams;
  const categoryId = params.category;
  const page = Math.max(Number(params.page ?? "0") || 0, 0);

  const [categories, products] = await Promise.all([
    apiAuthed<CategoryResponse[]>("/api/v1/catalog/categories"),
    apiAuthed<ProductListResponse>(
      `/api/v1/catalog/products?page=${page}&size=${PAGE_SIZE}${
        categoryId ? `&categoryId=${categoryId}` : ""
      }`,
    ),
  ]);

  const items = products.items ?? [];
  const totalPages = products.totalPages ?? 0;
  const pricingVisible = products.pricingVisible ?? false;

  return (
    <main className="mx-auto w-full max-w-6xl flex-1 px-6 py-10">
      <div className="mb-2 flex items-baseline justify-between gap-4">
        <h1 className="text-2xl font-semibold tracking-tight">Catalog</h1>
        <p className="text-muted-foreground text-sm">
          {products.totalItems ?? 0} products
        </p>
      </div>

      {!pricingVisible && (
        <p className="text-muted-foreground mb-4 text-sm">
          Prices unlock once your company is approved — you can browse the full
          range in the meantime.
        </p>
      )}

      {/* Category filter — server-rendered links, zero client JS. */}
      <div className="mb-8 flex flex-wrap items-center gap-2">
        <CategoryPill href={catalogHref()} active={!categoryId}>
          All materials
        </CategoryPill>
        {categories.map((category) => (
          <CategoryPill
            key={category.id}
            href={catalogHref(category.id)}
            active={categoryId === category.id}
          >
            {category.name}
          </CategoryPill>
        ))}
      </div>

      {items.length === 0 ? (
        <Empty className="border">
          <EmptyHeader>
            <EmptyMedia variant="icon">
              <PackageSearch />
            </EmptyMedia>
            <EmptyTitle>No products here yet</EmptyTitle>
            <EmptyDescription>
              Try another category, or check back soon.
            </EmptyDescription>
          </EmptyHeader>
        </Empty>
      ) : (
        <FadeIn>
          <CatalogGrid items={items} pricingVisible={pricingVisible} />
        </FadeIn>
      )}

      {totalPages > 1 && (
        <div className="mt-10 flex items-center justify-center gap-3">
          <Button
            variant="outline"
            size="sm"
            disabled={page === 0}
            render={<Link href={catalogHref(categoryId, page - 1)} />}
          >
            Previous
          </Button>
          <span className="text-muted-foreground text-sm tabular-nums">
            Page {page + 1} of {totalPages}
          </span>
          <Button
            variant="outline"
            size="sm"
            disabled={page + 1 >= totalPages}
            render={<Link href={catalogHref(categoryId, page + 1)} />}
          >
            Next
          </Button>
        </div>
      )}
    </main>
  );
}

function CategoryPill({
  href,
  active,
  children,
}: {
  href: string;
  active: boolean;
  children: React.ReactNode;
}) {
  return (
    <Link
      href={href}
      className={cn(
        "rounded-full border px-3 py-1.5 text-sm font-medium transition-colors",
        active
          ? "border-primary bg-primary text-primary-foreground"
          : "border-input text-muted-foreground hover:text-foreground hover:bg-muted/50",
      )}
    >
      {children}
    </Link>
  );
}
