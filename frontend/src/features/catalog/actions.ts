"use server";

import { ApiError } from "@/lib/api";
import { apiAuthed } from "@/lib/server-api";
import type { components } from "@/lib/api-types.gen";

type ProductDetailResponse = components["schemas"]["ProductDetailResponse"];

export type ProductDetailResult =
  | { status: "success"; detail: ProductDetailResponse }
  | { status: "error"; message: string };

export async function fetchProductDetail(
  publicId: string,
): Promise<ProductDetailResult> {
  try {
    const detail = await apiAuthed<ProductDetailResponse>(
      `/api/v1/catalog/products/${publicId}`,
    );
    return { status: "success", detail };
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      return {
        status: "error",
        message: "This product is no longer available.",
      };
    }
    return { status: "error", message: "Could not load product details." };
  }
}
