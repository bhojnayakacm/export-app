package com.exportapp.api.ledger;

/**
 * What a ledger entry represents, complementing the CREDIT/DEBIT direction.
 * The database CHECK binds kind to direction: MARGIN_CREDIT is always CREDIT;
 * MARGIN_REVERSAL and SETTLEMENT are always DEBIT.
 */
public enum LedgerEntryKind {
	/** Partner margin earned when a buyer order is placed. */
	MARGIN_CREDIT,
	/** Compensating entry for a rejected order's margin. */
	MARGIN_REVERSAL,
	/** Offline LC payment received from the partner, recorded by the exporter. */
	SETTLEMENT
}
