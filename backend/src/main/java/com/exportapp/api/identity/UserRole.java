package com.exportapp.api.identity;

/**
 * Role of a user <em>within their organization</em>. Platform-level authority is
 * always the combination of this role and the organization's type (e.g. an
 * ORG_ADMIN of the EXPORTER organization is platform staff).
 */
public enum UserRole {
	ORG_ADMIN,
	PURCHASING_AGENT
}
