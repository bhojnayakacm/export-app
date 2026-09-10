package com.exportapp.api.ledger.web;

import com.exportapp.api.common.security.AuthenticatedPrincipal;
import com.exportapp.api.ledger.LedgerQueryService;
import com.exportapp.api.ledger.web.dto.PartnerLedgerResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** A delivery partner's own LC statement — tenant identity from the token. */
@RestController
@RequestMapping("/api/v1/partner/ledger")
@PreAuthorize("hasAuthority('ORG_TYPE_DELIVERY_PARTNER')")
@Tag(name = "Partner · Ledger", description = "Own LC balance and statement (delivery partners only)")
class PartnerLedgerController {

	private final LedgerQueryService ledgerQueryService;

	PartnerLedgerController(LedgerQueryService ledgerQueryService) {
		this.ledgerQueryService = ledgerQueryService;
	}

	@Operation(summary = "Current LC balance with the newest-first statement")
	@GetMapping
	PartnerLedgerResponse statement(@AuthenticationPrincipal Jwt jwt) {
		return ledgerQueryService
				.partnerStatement(AuthenticatedPrincipal.from(jwt).organizationId());
	}

}
