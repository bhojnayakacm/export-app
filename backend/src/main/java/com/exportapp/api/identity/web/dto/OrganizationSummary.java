package com.exportapp.api.identity.web.dto;

import com.exportapp.api.identity.Organization;
import com.exportapp.api.identity.OrganizationStatus;
import com.exportapp.api.identity.OrganizationType;
import java.util.UUID;

public record OrganizationSummary(UUID id, String name, OrganizationType type,
		OrganizationStatus status) {

	public static OrganizationSummary from(Organization organization) {
		return new OrganizationSummary(organization.getPublicId(), organization.getName(),
				organization.getType(), organization.getStatus());
	}

}
