"use server";

import { ApiError } from "@/lib/api";
import { apiAuthed } from "@/lib/server-api";
import type { components } from "@/lib/api-types.gen";

type PartnerOrderSummary = components["schemas"]["PartnerOrderSummary"];

export type PartnerOrderAction =
  "IN_TRANSIT" | "DELIVERED" | "REJECTED_BY_PARTNER";

export type UpdateOrderStatusResult =
  | { status: "success"; order: PartnerOrderSummary }
  | { status: "error"; message: string };

export async function updatePartnerOrderStatus(
  orderId: string,
  target: PartnerOrderAction,
): Promise<UpdateOrderStatusResult> {
  try {
    const order = await apiAuthed<PartnerOrderSummary>(
      `/api/v1/partner/orders/${orderId}/status`,
      { method: "PATCH", body: JSON.stringify({ status: target }) },
    );
    return { status: "success", order };
  } catch (error) {
    if (error instanceof ApiError) {
      return { status: "error", message: error.message };
    }
    return { status: "error", message: "Update failed. Please try again." };
  }
}
