package com.exportapp.api.partners.web;

import com.exportapp.api.common.security.AuthenticatedPrincipal;
import com.exportapp.api.identity.OrganizationDirectory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Delivery-partner directory used at checkout. Only APPROVED partners are
 * listed, and the caller's own organization is excluded server-side (a partner
 * cannot deliver its own order).
 */
@RestController
@RequestMapping("/api/v1/partners")
@Tag(name = "Partners", description = "Approved delivery partners selectable at checkout")
class PartnerController {

	public record PartnerResponse(UUID id, String name) {
	}

	private final OrganizationDirectory organizationDirectory;

	PartnerController(OrganizationDirectory organizationDirectory) {
		this.organizationDirectory = organizationDirectory;
	}

	@Operation(summary = "List approved delivery partners (excluding the caller's organization)")
	@GetMapping
	List<PartnerResponse> partners(@AuthenticationPrincipal Jwt jwt) {
		AuthenticatedPrincipal principal = AuthenticatedPrincipal.from(jwt);
		return organizationDirectory.approvedDeliveryPartners(principal.organizationId()).stream()
				.map(partner -> new PartnerResponse(partner.publicId(), partner.name()))
				.toList();
	}

}
