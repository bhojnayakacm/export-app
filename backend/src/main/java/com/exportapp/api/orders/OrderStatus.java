package com.exportapp.api.orders;

/**
 * Lifecycle of a fabricator order. Orders enter PENDING_PARTNER_APPROVAL; the
 * chosen delivery partner moves them onward (transition endpoints land with
 * the partner-fulfilment feature).
 */
public enum OrderStatus {
	PENDING_PARTNER_APPROVAL,
	IN_TRANSIT,
	DELIVERED
}
