package com.exportapp.api.identity.web.dto;

import com.exportapp.api.identity.OrganizationType;

/**
 * Organization types a company may choose at self-registration. EXPORTER (the
 * platform owner) is intentionally not representable here, so it can never be
 * self-registered — Jackson rejects it at deserialization with a 400.
 */
public enum RegistrableOrganizationType {

	STANDARD_FABRICATOR,
	DELIVERY_PARTNER;

	public OrganizationType toOrganizationType() {
		return OrganizationType.valueOf(name());
	}

}
