package com.exportapp.api.common.security;

/**
 * Names of the custom claims carried by every access token. The token is the
 * single source of tenant identity: business modules must derive the acting
 * organization from {@link #ORGANIZATION_ID} — never from request parameters.
 */
public final class JwtClaims {

	public static final String USER_ID = "uid";
	public static final String ORGANIZATION_ID = "org";
	public static final String ROLE = "role";
	public static final String ORGANIZATION_TYPE = "org_type";

	private JwtClaims() {
	}

}
