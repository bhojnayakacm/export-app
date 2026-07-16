"use server";

import { ApiError } from "@/lib/api";
import { apiAuthed } from "@/lib/server-api";
import type { components } from "@/lib/api-types.gen";

type OrganizationAdminItem = components["schemas"]["OrganizationAdminItem"];

export type DecisionResult =
  | { status: "success"; item: OrganizationAdminItem }
  | { status: "error"; message: string };

async function decide(
  organizationId: string,
  decision: "approve" | "reject",
): Promise<DecisionResult> {
  try {
    const item = await apiAuthed<OrganizationAdminItem>(
      `/api/v1/admin/organizations/${organizationId}/${decision}`,
      { method: "POST" },
    );
    return { status: "success", item };
  } catch (error) {
    if (error instanceof ApiError) {
      return { status: "error", message: error.message };
    }
    return { status: "error", message: "Action failed. Please try again." };
  }
}

export async function approveOrganization(organizationId: string) {
  return decide(organizationId, "approve");
}

export async function rejectOrganization(organizationId: string) {
  return decide(organizationId, "reject");
}
