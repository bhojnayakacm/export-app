package com.exportapp.api.identity;

/**
 * What kind of company an organization is on the platform. DELIVERY_PARTNER is
 * a fabricator with hub-distribution duties; EXPORTER is the platform owner and
 * can never be self-registered.
 */
public enum OrganizationType {
	EXPORTER,
	STANDARD_FABRICATOR,
	DELIVERY_PARTNER
}
