package com.exportapp.api.ledger.web.dto;

import java.util.List;

/** A partner's LC statement: current balance plus newest-first entries. */
public record PartnerLedgerResponse(
		long balanceCents,
		String currency,
		List<LedgerEntryResponse> entries) {
}
