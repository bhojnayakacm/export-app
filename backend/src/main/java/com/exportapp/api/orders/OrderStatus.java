package com.exportapp.api.orders;

/**
 * Lifecycle of a fabricator order. Allowed transitions (enforced by the
 * {@link Order} state machine): PENDING_PARTNER_APPROVAL → IN_TRANSIT →
 * DELIVERED, and PENDING_PARTNER_APPROVAL → REJECTED_BY_PARTNER (which
 * triggers the compensating ledger entry).
 */
public enum OrderStatus {
	PENDING_PARTNER_APPROVAL,
	IN_TRANSIT,
	DELIVERED,
	REJECTED_BY_PARTNER
}
