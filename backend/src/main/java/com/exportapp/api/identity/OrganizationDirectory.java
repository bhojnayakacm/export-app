package com.exportapp.api.identity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public, read-only view of organizations for other modules — the sanctioned
 * cross-module entry point (modules must not touch identity repositories or
 * entities directly). Returns immutable refs, never entities.
 *
 * <p>Approval status is intentionally checked against the database, not the
 * JWT: an organization approved five seconds ago must see prices without
 * re-logging in, and a rejected one must lose access even with a live token.
 */
@Service
public class OrganizationDirectory {

	/** Immutable cross-module reference to a delivery-partner organization. */
	public record PartnerRef(long id, UUID publicId, String name) {
	}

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

	/** The partner iff it exists, is a DELIVERY_PARTNER and is APPROVED. */
	@Transactional(readOnly = true)
	public Optional<PartnerRef> findApprovedDeliveryPartner(UUID publicId) {
		return organizationRepository.findByPublicId(publicId)
				.filter(organization -> organization.getType() == OrganizationType.DELIVERY_PARTNER)
				.filter(organization -> organization.getStatus() == OrganizationStatus.APPROVED)
				.map(OrganizationDirectory::toPartnerRef);
	}

	/** All approved delivery partners, excluding the caller's own organization. */
	@Transactional(readOnly = true)
	public List<PartnerRef> approvedDeliveryPartners(long excludeOrganizationId) {
		return organizationRepository
				.findTop500ByTypeAndStatusOrderByNameAsc(OrganizationType.DELIVERY_PARTNER,
						OrganizationStatus.APPROVED)
				.stream()
				.filter(organization -> organization.getId() != excludeOrganizationId)
				.map(OrganizationDirectory::toPartnerRef)
				.toList();
	}

	private static PartnerRef toPartnerRef(Organization organization) {
		return new PartnerRef(organization.getId(), organization.getPublicId(), organization.getName());
	}

}
