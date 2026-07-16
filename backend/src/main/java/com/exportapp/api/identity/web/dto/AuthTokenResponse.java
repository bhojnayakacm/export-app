package com.exportapp.api.identity.web.dto;

public record AuthTokenResponse(
		String accessToken,
		String tokenType,
		long expiresInSeconds,
		UserSummary user,
		OrganizationSummary organization) {
}
