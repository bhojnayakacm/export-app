package com.exportapp.api.identity;

/**
 * Vetting lifecycle of a registered company. New registrations start PENDING;
 * exporter staff approve or reject them.
 */
public enum OrganizationStatus {
	PENDING,
	APPROVED,
	REJECTED
}
