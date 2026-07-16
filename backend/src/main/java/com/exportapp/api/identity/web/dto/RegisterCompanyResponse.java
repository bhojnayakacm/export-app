package com.exportapp.api.identity.web.dto;

import com.exportapp.api.identity.OrganizationStatus;
import java.util.UUID;

public record RegisterCompanyResponse(UUID organizationId, OrganizationStatus status) {
}
