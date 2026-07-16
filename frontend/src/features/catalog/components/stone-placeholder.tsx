import { Layers } from "lucide-react";

/**
 * Deterministic CSS-gradient stand-in for product photography until the media
 * bucket exists: same product name → same stone tone. Zero network cost,
 * inherently CLS-free inside an aspect-ratio box.
 */
const GRADIENTS = [
  "bg-gradient-to-br from-neutral-300 via-neutral-400 to-neutral-600",
  "bg-gradient-to-br from-stone-300 via-stone-400 to-stone-600",
  "bg-gradient-to-br from-zinc-400 via-zinc-500 to-zinc-700",
  "bg-gradient-to-br from-neutral-500 via-neutral-600 to-neutral-800",
  "bg-gradient-to-br from-stone-500 via-stone-600 to-stone-800",
];

export function StonePlaceholder({ seed }: { seed: string }) {
  let hash = 0;
  for (const char of seed) {
    hash = (hash * 31 + char.charCodeAt(0)) | 0;
  }
  const gradient = GRADIENTS[Math.abs(hash) % GRADIENTS.length];

  return (
    <div aria-hidden className={`absolute inset-0 ${gradient}`}>
      <div className="absolute inset-0 [background:radial-gradient(120%_90%_at_20%_0%,rgb(255_255_255/0.25),transparent_55%)]" />
      <Layers className="absolute right-3 bottom-3 size-5 text-white/25" />
    </div>
  );
}
