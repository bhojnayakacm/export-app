package com.exportapp.api.ledger;

/**
 * Direction of an LC ledger posting from the delivery partner's perspective:
 * CREDIT increases what the partner has earned (e.g. order margin), DEBIT
 * decreases it (e.g. future settlements against their LC).
 */
public enum LedgerEntryType {
	CREDIT,
	DEBIT
}
