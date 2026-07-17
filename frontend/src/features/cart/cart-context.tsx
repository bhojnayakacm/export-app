"use client";

import {
  createContext,
  useContext,
  useEffect,
  useMemo,
  useReducer,
} from "react";

/**
 * Client-side cart, persisted per browser in localStorage. Prices shown here
 * are indicative only — the backend re-snapshots authoritative prices at
 * checkout. Single-currency by design: the API rejects mixed-currency orders,
 * so the cart refuses mismatched lines up front.
 */
export interface CartLine {
  variantId: string;
  productId: string;
  productName: string;
  specLabel: string;
  priceCents: number;
  currency: string;
  quantity: number;
}

const STORAGE_KEY = "exportapp.cart.v1";
const MAX_QUANTITY = 500;

type CartState = { hydrated: boolean; lines: CartLine[] };

type CartAction =
  | { type: "hydrate"; lines: CartLine[] }
  | { type: "add"; line: CartLine }
  | { type: "remove"; variantId: string }
  | { type: "setQuantity"; variantId: string; quantity: number }
  | { type: "clear" };

function clampQuantity(quantity: number): number {
  return Math.min(Math.max(Math.trunc(quantity), 1), MAX_QUANTITY);
}

function reducer(state: CartState, action: CartAction): CartState {
  switch (action.type) {
    case "hydrate":
      return { hydrated: true, lines: action.lines };
    case "add": {
      const existing = state.lines.find(
        (line) => line.variantId === action.line.variantId,
      );
      const lines = existing
        ? state.lines.map((line) =>
            line.variantId === action.line.variantId
              ? {
                  ...line,
                  quantity: clampQuantity(line.quantity + action.line.quantity),
                }
              : line,
          )
        : [
            ...state.lines,
            { ...action.line, quantity: clampQuantity(action.line.quantity) },
          ];
      return { ...state, lines };
    }
    case "remove":
      return {
        ...state,
        lines: state.lines.filter(
          (line) => line.variantId !== action.variantId,
        ),
      };
    case "setQuantity":
      return {
        ...state,
        lines: state.lines.map((line) =>
          line.variantId === action.variantId
            ? { ...line, quantity: clampQuantity(action.quantity) }
            : line,
        ),
      };
    case "clear":
      return { ...state, lines: [] };
  }
}

export type AddResult = { ok: true } | { ok: false; reason: string };

interface CartContextValue {
  hydrated: boolean;
  lines: CartLine[];
  count: number;
  totalCents: number;
  currency: string | null;
  add: (line: CartLine) => AddResult;
  remove: (variantId: string) => void;
  setQuantity: (variantId: string, quantity: number) => void;
  clear: () => void;
}

const CartContext = createContext<CartContextValue | null>(null);

export function CartProvider({ children }: { children: React.ReactNode }) {
  const [state, dispatch] = useReducer(reducer, { hydrated: false, lines: [] });

  useEffect(() => {
    let lines: CartLine[] = [];
    try {
      const raw = window.localStorage.getItem(STORAGE_KEY);
      const parsed: unknown = raw ? JSON.parse(raw) : [];
      if (Array.isArray(parsed)) {
        lines = parsed.filter(
          (line): line is CartLine =>
            typeof line === "object" &&
            line !== null &&
            typeof (line as CartLine).variantId === "string" &&
            typeof (line as CartLine).quantity === "number",
        );
      }
    } catch {
      lines = [];
    }
    dispatch({ type: "hydrate", lines });
  }, []);

  useEffect(() => {
    if (state.hydrated) {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(state.lines));
    }
  }, [state]);

  const value = useMemo<CartContextValue>(() => {
    const currency = state.lines[0]?.currency ?? null;
    return {
      hydrated: state.hydrated,
      lines: state.lines,
      count: state.lines.reduce((sum, line) => sum + line.quantity, 0),
      totalCents: state.lines.reduce(
        (sum, line) => sum + line.priceCents * line.quantity,
        0,
      ),
      currency,
      add: (line) => {
        if (currency && line.currency !== currency) {
          return {
            ok: false,
            reason: `Your cart is in ${currency}. Complete that order before adding ${line.currency} items.`,
          };
        }
        dispatch({ type: "add", line });
        return { ok: true };
      },
      remove: (variantId) => dispatch({ type: "remove", variantId }),
      setQuantity: (variantId, quantity) =>
        dispatch({ type: "setQuantity", variantId, quantity }),
      clear: () => dispatch({ type: "clear" }),
    };
  }, [state]);

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}

export function useCart(): CartContextValue {
  const context = useContext(CartContext);
  if (!context) {
    throw new Error("useCart must be used within <CartProvider>");
  }
  return context;
}
