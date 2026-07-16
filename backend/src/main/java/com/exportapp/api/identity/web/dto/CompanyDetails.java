package com.exportapp.api.identity.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CompanyDetails(
		@NotBlank @Size(min = 2, max = 200) String name,
		@NotBlank @Size(min = 3, max = 50) String taxNumber,
		@NotBlank @Size(min = 3, max = 50) String licenseNumber,
		@NotNull RegistrableOrganizationType type) {
}
