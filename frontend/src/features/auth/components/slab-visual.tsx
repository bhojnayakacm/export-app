"use client";

import { m } from "motion/react";
import { Badge } from "@/components/ui/badge";

/**
 * Decorative onboarding pane: three floating stone slabs over a logistics
 * grid. Deliberately zero-cost engineering: pure CSS gradients (no images, no
 * WebGL) and compositor-only animation (translateY/rotate) through the shared
 * LazyMotion runtime. Honours prefers-reduced-motion via the global
 * MotionConfig. Committed dark design in both themes.
 */

const SLABS = [
  {
    position: "top-[6%]",
    rotation: "-rotate-6",
    gradient:
      "bg-gradient-to-br from-neutral-300 via-neutral-400 to-neutral-600",
    duration: 9,
    delay: 0,
  },
  {
    position: "top-[35%]",
    rotation: "rotate-3",
    gradient: "bg-gradient-to-br from-stone-400 via-stone-500 to-stone-700",
    duration: 7.5,
    delay: 0.8,
  },
  {
    position: "top-[64%]",
    rotation: "-rotate-2",
    gradient:
      "bg-gradient-to-br from-neutral-600 via-neutral-700 to-neutral-900",
    duration: 8.5,
    delay: 1.6,
  },
] as const;

export function SlabVisual() {
  return (
    <div
      aria-hidden
      className="relative hidden overflow-hidden bg-neutral-950 p-10 lg:flex lg:flex-col lg:justify-between"
    >
      {/* Logistics grid, faded towards the edges. */}
      <div className="absolute inset-0 [background-image:linear-gradient(to_right,rgb(255_255_255/0.4)_1px,transparent_1px),linear-gradient(to_bottom,rgb(255_255_255/0.4)_1px,transparent_1px)] [mask-image:radial-gradient(ellipse_at_center,black_30%,transparent_78%)] [background-size:56px_56px] opacity-[0.13]" />

      <p className="relative text-sm font-semibold tracking-tight text-neutral-100">
        ExportApp
        <span className="text-neutral-500">
          {" "}
          · direct from the manufacturer
        </span>
      </p>

      <div className="relative mx-auto my-10 w-full max-w-sm flex-1">
        {SLABS.map((slab, index) => (
          <div
            key={index}
            className={`absolute inset-x-4 ${slab.position} ${slab.rotation}`}
          >
            <m.div
              initial={false}
              animate={{
                y: [0, -12, 0],
                rotate: [0, index % 2 === 0 ? 1.2 : -1.2, 0],
              }}
              transition={{
                duration: slab.duration,
                delay: slab.delay,
                repeat: Infinity,
                ease: "easeInOut",
              }}
              className={`relative h-36 rounded-2xl border border-white/10 shadow-2xl shadow-black/50 ${slab.gradient}`}
            >
              {/* Polished-surface highlight and slab edge. */}
              <div className="absolute inset-0 rounded-2xl [background:radial-gradient(120%_90%_at_20%_0%,rgb(255_255_255/0.28),transparent_55%)]" />
              <div className="absolute inset-x-0 bottom-0 h-2.5 rounded-b-2xl bg-black/25" />
            </m.div>
          </div>
        ))}
      </div>

      <div className="relative space-y-4">
        <p className="max-w-md text-lg leading-snug font-medium text-balance text-neutral-200">
          Source-priced quartz, tiles and stone — landed at your workshop by a
          local partner you choose.
        </p>
        <div className="flex flex-wrap gap-2">
          {[
            "Direct from manufacturer",
            "LC-backed fulfilment",
            "Final-mile partners",
          ].map((chip) => (
            <Badge
              key={chip}
              variant="outline"
              className="border-white/15 bg-white/5 text-neutral-300"
            >
              {chip}
            </Badge>
          ))}
        </div>
      </div>
    </div>
  );
}
