package com.exportapp.api.ledger.web.dto;

import com.exportapp.api.identity.OrganizationStatus;
import java.time.Instant;
import java.util.UUID;

/** Admin finance row: one delivery partner and their outstanding LC balance. */
public record PartnerBalanceResponse(
		UUID partnerId,
		String partnerName,
		OrganizationStatus partnerStatus,
		long balanceCents,
		String currency,
		Instant lastEntryAt) {
}
