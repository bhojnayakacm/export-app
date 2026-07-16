package com.exportapp.api.identity.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record RegisterCompanyRequest(
		@NotNull @Valid CompanyDetails company,
		@NotNull @Valid AdminUserDetails admin) {
}
