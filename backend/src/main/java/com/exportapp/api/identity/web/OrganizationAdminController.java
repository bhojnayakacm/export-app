package com.exportapp.api.identity.web;

import com.exportapp.api.identity.OrganizationAdminService;
import com.exportapp.api.identity.OrganizationStatus;
import com.exportapp.api.identity.web.dto.OrganizationAdminItem;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Vetting queue for registered companies. Restricted to users of the EXPORTER
 * (platform) organization via method security — the JWT's org_type authority.
 */
@RestController
@RequestMapping("/api/v1/admin/organizations")
@PreAuthorize("hasAuthority('ORG_TYPE_EXPORTER')")
@Tag(name = "Admin · Organizations", description = "Approval queue for registered companies (exporter staff only)")
class OrganizationAdminController {

	private final OrganizationAdminService organizationAdminService;

	OrganizationAdminController(OrganizationAdminService organizationAdminService) {
		this.organizationAdminService = organizationAdminService;
	}

	@Operation(summary = "List organizations by status (defaults to the PENDING queue)")
	@GetMapping
	List<OrganizationAdminItem> list(@RequestParam(defaultValue = "PENDING") OrganizationStatus status) {
		return organizationAdminService.list(status);
	}

	@Operation(summary = "Approve a pending organization")
	@PostMapping("/{publicId}/approve")
	OrganizationAdminItem approve(@PathVariable UUID publicId) {
		return organizationAdminService.approve(publicId);
	}

	@Operation(summary = "Reject a pending organization")
	@PostMapping("/{publicId}/reject")
	OrganizationAdminItem reject(@PathVariable UUID publicId) {
		return organizationAdminService.reject(publicId);
	}

}
