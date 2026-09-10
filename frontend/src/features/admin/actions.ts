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

type LedgerEntryResponse = components["schemas"]["LedgerEntryResponse"];

export type SettlementResult =
  | { status: "success"; entry: LedgerEntryResponse }
  | { status: "error"; message: string };

export async function settlePartnerLedger(
  partnerId: string,
  amountCents: number,
  referenceNote: string,
): Promise<SettlementResult> {
  if (
    !Number.isInteger(amountCents) ||
    amountCents <= 0 ||
    !referenceNote.trim()
  ) {
    return {
      status: "error",
      message: "Enter a positive amount and a reference.",
    };
  }
  try {
    const entry = await apiAuthed<LedgerEntryResponse>(
      `/api/v1/admin/ledgers/${partnerId}/settle`,
      {
        method: "POST",
        body: JSON.stringify({
          amountCents,
          referenceNote: referenceNote.trim(),
        }),
      },
    );
    return { status: "success", entry };
  } catch (error) {
    if (error instanceof ApiError) {
      return { status: "error", message: error.message };
    }
    return { status: "error", message: "Settlement failed. Please try again." };
  }
}
