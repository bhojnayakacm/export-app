"use client";

import { useState } from "react";
import { Check, Truck } from "lucide-react";
import { Input } from "@/components/ui/input";
import { cn } from "@/lib/utils";
import type { components } from "@/lib/api-types.gen";

type PartnerResponse = components["schemas"]["PartnerResponse"];

/**
 * Searchable delivery-partner selector. Fixed-height scroll area so filtering
 * never moves surrounding layout.
 */
export function PartnerPicker({
  partners,
  selectedId,
  onSelect,
}: {
  partners: PartnerResponse[];
  selectedId: string | null;
  onSelect: (id: string) => void;
}) {
  const [query, setQuery] = useState("");
  const normalized = query.trim().toLowerCase();
  const filtered = partners.filter((partner) =>
    (partner.name ?? "").toLowerCase().includes(normalized),
  );

  return (
    <div>
      <Input
        value={query}
        onChange={(event) => setQuery(event.target.value)}
        placeholder="Search delivery partners…"
        aria-label="Search delivery partners"
      />
      <div
        role="radiogroup"
        aria-label="Delivery partner"
        className="mt-3 h-72 space-y-2 overflow-y-auto pr-1"
      >
        {filtered.map((partner) => {
          const selected = partner.id === selectedId;
          return (
            <button
              key={partner.id}
              type="button"
              role="radio"
              aria-checked={selected}
              onClick={() => partner.id && onSelect(partner.id)}
              className={cn(
                "flex w-full items-center gap-3 rounded-lg border p-3 text-left transition-colors",
                selected
                  ? "border-primary ring-primary bg-primary/5 ring-1"
                  : "border-input hover:bg-muted/50",
              )}
            >
              <span className="bg-muted flex size-8 shrink-0 items-center justify-center rounded-full">
                <Truck className="text-muted-foreground size-4" />
              </span>
              <span className="min-w-0 flex-1">
                <span className="block truncate text-sm font-medium">
                  {partner.name}
                </span>
                <span className="text-muted-foreground block text-xs">
                  Local hub · final-mile delivery
                </span>
              </span>
              {selected && <Check className="text-primary size-4 shrink-0" />}
            </button>
          );
        })}
        {filtered.length === 0 && (
          <p className="text-muted-foreground px-1 py-8 text-center text-sm">
            No partners match “{query}”.
          </p>
        )}
      </div>
    </div>
  );
}
