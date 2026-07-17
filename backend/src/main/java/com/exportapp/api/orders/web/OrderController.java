package com.exportapp.api.orders.web;

import com.exportapp.api.common.security.AuthenticatedPrincipal;
import com.exportapp.api.orders.OrderService;
import com.exportapp.api.orders.web.dto.OrderResponse;
import com.exportapp.api.orders.web.dto.OrderSummaryResponse;
import com.exportapp.api.orders.web.dto.PlaceOrderRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders", description = "Fabricator checkout and order history (tenant-scoped)")
class OrderController {

	private final OrderService orderService;

	OrderController(OrderService orderService) {
		this.orderService = orderService;
	}

	@Operation(summary = "Place an order: snapshots items and records the partner's LC margin atomically")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	OrderResponse placeOrder(@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody PlaceOrderRequest request) {
		return orderService.placeOrder(AuthenticatedPrincipal.from(jwt), request);
	}

	@Operation(summary = "My organization's most recent orders")
	@GetMapping
	List<OrderSummaryResponse> myOrders(@AuthenticationPrincipal Jwt jwt) {
		return orderService.myOrders(AuthenticatedPrincipal.from(jwt));
	}

	@Operation(summary = "Order detail with snapshotted line items")
	@GetMapping("/{publicId}")
	OrderResponse orderDetail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID publicId) {
		return orderService.orderDetail(AuthenticatedPrincipal.from(jwt), publicId);
	}

}
