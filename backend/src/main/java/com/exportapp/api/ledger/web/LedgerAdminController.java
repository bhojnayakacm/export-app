package com.exportapp.api.ledger.web;

import com.exportapp.api.common.error.ResourceNotFoundException;
import com.exportapp.api.identity.OrganizationDirectory;
import com.exportapp.api.identity.OrganizationDirectory.PartnerRef;
import com.exportapp.api.ledger.LcLedgerService;
import com.exportapp.api.ledger.LedgerQueryService;
import com.exportapp.api.ledger.web.dto.LedgerEntryResponse;
import com.exportapp.api.ledger.web.dto.PartnerBalanceResponse;
import com.exportapp.api.ledger.web.dto.SettlementRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Exporter finance console: partner balances and offline LC settlements. */
@RestController
@RequestMapping("/api/v1/admin/ledgers")
@PreAuthorize("hasAuthority('ORG_TYPE_EXPORTER')")
@Tag(name = "Admin · Ledgers", description = "Partner LC balances and settlement recording (exporter staff only)")
class LedgerAdminController {

	private final LedgerQueryService ledgerQueryService;
	private final LcLedgerService ledgerService;
	private final OrganizationDirectory organizationDirectory;

	LedgerAdminController(LedgerQueryService ledgerQueryService, LcLedgerService ledgerService,
			OrganizationDirectory organizationDirectory) {
		this.ledgerQueryService = ledgerQueryService;
		this.ledgerService = ledgerService;
		this.organizationDirectory = organizationDirectory;
	}

	@Operation(summary = "All delivery partners with their outstanding LC balances")
	@GetMapping
	List<PartnerBalanceResponse> partnerBalances() {
		return ledgerQueryService.partnerBalances();
	}

	@Operation(summary = "Record an offline LC payment received from a partner (capped at the outstanding balance)")
	@PostMapping("/{partnerId}/settle")
	@ResponseStatus(HttpStatus.CREATED)
	LedgerEntryResponse settle(@PathVariable UUID partnerId,
			@Valid @RequestBody SettlementRequest request) {
		PartnerRef partner = organizationDirectory.findDeliveryPartner(partnerId)
				.orElseThrow(() -> new ResourceNotFoundException("Delivery partner not found."));
		return LedgerEntryResponse.from(ledgerService.recordSettlement(partner.id(),
				request.amountCents(), request.referenceNote().trim()));
	}

}
