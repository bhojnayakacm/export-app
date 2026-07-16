package com.exportapp.api.identity;

import com.exportapp.api.common.error.ResourceNotFoundException;
import com.exportapp.api.identity.web.dto.OrganizationAdminItem;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganizationAdminService {

	private static final Logger log = LoggerFactory.getLogger(OrganizationAdminService.class);

	private final OrganizationRepository organizationRepository;

	OrganizationAdminService(OrganizationRepository organizationRepository) {
		this.organizationRepository = organizationRepository;
	}

	@Transactional(readOnly = true)
	public List<OrganizationAdminItem> list(OrganizationStatus status) {
		return organizationRepository.findTop500ByStatusOrderByCreatedAtAsc(status).stream()
				.map(OrganizationAdminItem::from)
				.toList();
	}

	@Transactional
	public OrganizationAdminItem approve(UUID publicId) {
		Organization organization = requireOrganization(publicId);
		organization.approve();
		log.info("Organization {} approved", publicId);
		return OrganizationAdminItem.from(organization);
	}

	@Transactional
	public OrganizationAdminItem reject(UUID publicId) {
		Organization organization = requireOrganization(publicId);
		organization.reject();
		log.info("Organization {} rejected", publicId);
		return OrganizationAdminItem.from(organization);
	}

	private Organization requireOrganization(UUID publicId) {
		return organizationRepository.findByPublicId(publicId)
				.orElseThrow(() -> new ResourceNotFoundException("Organization not found."));
	}

}
