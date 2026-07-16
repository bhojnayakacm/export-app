package com.exportapp.api.identity;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public, read-only view of organizations for other modules — the sanctioned
 * cross-module entry point (modules must not touch identity repositories or
 * entities directly).
 *
 * <p>Approval status is intentionally checked against the database, not the
 * JWT: an organization approved five seconds ago must see prices without
 * re-logging in, and a rejected one must lose access even with a live token.
 */
@Service
public class OrganizationDirectory {

	private final OrganizationRepository organizationRepository;

	OrganizationDirectory(OrganizationRepository organizationRepository) {
		this.organizationRepository = organizationRepository;
	}

	@Transactional(readOnly = true)
	public boolean isApproved(long organizationId) {
		return organizationRepository.findById(organizationId)
				.map(organization -> organization.getStatus() == OrganizationStatus.APPROVED)
				.orElse(false);
	}

}
