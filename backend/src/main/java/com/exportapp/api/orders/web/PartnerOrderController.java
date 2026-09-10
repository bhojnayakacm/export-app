package com.exportapp.api.orders.web;

import com.exportapp.api.common.security.AuthenticatedPrincipal;
import com.exportapp.api.orders.PartnerOrderService;
import com.exportapp.api.orders.web.dto.PartnerOrderSummary;
import com.exportapp.api.orders.web.dto.UpdateOrderStatusRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Fulfilment console API for delivery partners. */
@RestController
@RequestMapping("/api/v1/partner/orders")
@PreAuthorize("hasAuthority('ORG_TYPE_DELIVERY_PARTNER')")
@Tag(name = "Partner · Orders", description = "Orders assigned to the delivery partner and their fulfilment lifecycle")
class PartnerOrderController {

	private final PartnerOrderService partnerOrderService;

	PartnerOrderController(PartnerOrderService partnerOrderService) {
		this.partnerOrderService = partnerOrderService;
	}

	@Operation(summary = "Orders assigned to my organization, newest first")
	@GetMapping
	List<PartnerOrderSummary> assignedOrders(@AuthenticationPrincipal Jwt jwt) {
		return partnerOrderService.assignedOrders(AuthenticatedPrincipal.from(jwt));
	}

	@Operation(summary = "Transition an order (accept → IN_TRANSIT, DELIVERED, or REJECTED_BY_PARTNER with automatic margin reversal)")
	@PatchMapping("/{publicId}/status")
	PartnerOrderSummary updateStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID publicId,
			@Valid @RequestBody UpdateOrderStatusRequest request) {
		return partnerOrderService.updateStatus(AuthenticatedPrincipal.from(jwt), publicId,
				request.status());
	}

}
