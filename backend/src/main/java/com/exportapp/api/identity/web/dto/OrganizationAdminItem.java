package com.exportapp.api.identity.web.dto;

import com.exportapp.api.identity.Organization;
import com.exportapp.api.identity.OrganizationStatus;
import com.exportapp.api.identity.OrganizationType;
import java.time.Instant;
import java.util.UUID;

/**
 * Admin-queue view of an organization. Unlike {@link OrganizationSummary} it
 * exposes vetting data (tax/license numbers, registration time) — exporter
 * staff only.
 */
public record OrganizationAdminItem(
		UUID id,
		String name,
		String taxNumber,
		String licenseNumber,
		OrganizationType type,
		OrganizationStatus status,
		Instant registeredAt) {

	public static OrganizationAdminItem from(Organization organization) {
		return new OrganizationAdminItem(organization.getPublicId(), organization.getName(),
				organization.getTaxNumber(), organization.getLicenseNumber(), organization.getType(),
				organization.getStatus(), organization.getCreatedAt());
	}

}
