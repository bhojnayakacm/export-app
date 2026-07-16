package com.exportapp.api.common.security;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Tenant-aware identity extracted from a validated access token. Claims are
 * trusted because the signature was verified — no database round-trip per
 * request. Role/type are strings here to keep {@code common} free of domain
 * enums; modules convert as needed.
 */
public record AuthenticatedPrincipal(long userId, long organizationId, String role,
		String organizationType) {

	public static AuthenticatedPrincipal from(Jwt jwt) {
		return new AuthenticatedPrincipal(
				requiredLongClaim(jwt, JwtClaims.USER_ID),
				requiredLongClaim(jwt, JwtClaims.ORGANIZATION_ID),
				jwt.getClaimAsString(JwtClaims.ROLE),
				jwt.getClaimAsString(JwtClaims.ORGANIZATION_TYPE));
	}

	private static long requiredLongClaim(Jwt jwt, String name) {
		if (jwt.getClaim(name) instanceof Number number) {
			return number.longValue();
		}
		throw new IllegalStateException("Access token is missing required numeric claim: " + name);
	}

}
