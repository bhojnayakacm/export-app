package com.exportapp.api.ledger.web.dto;

import com.exportapp.api.ledger.LcLedgerEntry;
import com.exportapp.api.ledger.LedgerEntryKind;
import com.exportapp.api.ledger.LedgerEntryType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
		UUID id,
		LedgerEntryType entryType,
		LedgerEntryKind entryKind,
		String currency,
		long amountCents,
		long balanceSnapshotCents,
		BigDecimal marginRatePercent,
		String description,
		String referenceNote,
		Instant createdAt) {

	public static LedgerEntryResponse from(LcLedgerEntry entry) {
		return new LedgerEntryResponse(entry.getPublicId(), entry.getEntryType(),
				entry.getEntryKind(), entry.getCurrency(), entry.getAmountCents(),
				entry.getBalanceSnapshotCents(), entry.getMarginRatePercent(),
				entry.getDescription(), entry.getReferenceNote(), entry.getCreatedAt());
	}

}
