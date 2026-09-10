package com.exportapp.api.identity;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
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

	/** Partner reference including vetting status, for admin finance views. */
	public record PartnerAccountRef(long id, UUID publicId, String name, OrganizationStatus status) {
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

	/** The partner iff it exists and is a DELIVERY_PARTNER — any vetting status. */
	@Transactional(readOnly = true)
	public Optional<PartnerRef> findDeliveryPartner(UUID publicId) {
		return organizationRepository.findByPublicId(publicId)
				.filter(organization -> organization.getType() == OrganizationType.DELIVERY_PARTNER)
				.map(OrganizationDirectory::toPartnerRef);
	}

	/** All delivery partners regardless of status, for admin finance views. */
	@Transactional(readOnly = true)
	public List<PartnerAccountRef> deliveryPartners() {
		return organizationRepository.findTop500ByTypeOrderByNameAsc(OrganizationType.DELIVERY_PARTNER)
				.stream()
				.map(organization -> new PartnerAccountRef(organization.getId(),
						organization.getPublicId(), organization.getName(), organization.getStatus()))
				.toList();
	}

	/** Display names for a set of organizations (e.g. buyers on partner orders). */
	@Transactional(readOnly = true)
	public Map<Long, String> organizationNames(Collection<Long> organizationIds) {
		return organizationRepository.findAllById(organizationIds).stream()
				.collect(Collectors.toMap(Organization::getId, Organization::getName));
	}

	private static PartnerRef toPartnerRef(Organization organization) {
		return new PartnerRef(organization.getId(), organization.getPublicId(), organization.getName());
	}

}
