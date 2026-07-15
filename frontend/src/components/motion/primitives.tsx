"use client";

import { m, type HTMLMotionProps } from "motion/react";

/**
 * Shared entrance primitives. All primitives in this file must animate
 * compositor-only properties (transform, opacity) — never width, height or
 * position — so they can never cause layout shift. They render through `m.*`
 * and therefore require the LazyMotion runtime mounted in <Providers>.
 */

type FadeInProps = HTMLMotionProps<"div"> & {
  /** Seconds to wait before the entrance starts (use for stagger effects). */
  delay?: number;
  /** Vertical offset in px the element rises from. */
  y?: number;
};

export function FadeIn({ delay = 0, y = 10, ...props }: FadeInProps) {
  return (
    <m.div
      initial={{ opacity: 0, y }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.35, delay, ease: [0.21, 0.47, 0.32, 0.98] }}
      {...props}
    />
  );
}
