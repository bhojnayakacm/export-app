"use server";

import { z } from "zod";
import { ApiError } from "@/lib/api";
import { apiAuthed } from "@/lib/server-api";
import type { components } from "@/lib/api-types.gen";

type OrderResponse = components["schemas"]["OrderResponse"];

const placeOrderSchema = z.object({
  deliveryPartnerId: z.uuid(),
  items: z
    .array(
      z.object({
        variantId: z.uuid(),
        quantity: z.number().int().min(1).max(500),
      }),
    )
    .min(1)
    .max(100),
});

export type PlaceOrderInput = z.infer<typeof placeOrderSchema>;

export type PlaceOrderResult =
  | { status: "success"; order: OrderResponse }
  | { status: "error"; message: string };

export async function placeOrder(
  input: PlaceOrderInput,
): Promise<PlaceOrderResult> {
  const parsed = placeOrderSchema.safeParse(input);
  if (!parsed.success) {
    return { status: "error", message: "Your cart contains invalid items." };
  }
  try {
    const order = await apiAuthed<OrderResponse>("/api/v1/orders", {
      method: "POST",
      body: JSON.stringify(parsed.data),
    });
    return { status: "success", order };
  } catch (error) {
    if (
      error instanceof ApiError &&
      (error.status === 409 || error.status === 404)
    ) {
      return { status: "error", message: error.message };
    }
    return {
      status: "error",
      message: "Checkout is temporarily unavailable. Please try again.",
    };
  }
}
