package com.exportapp.api.orders.web.dto;

import com.exportapp.api.orders.OrderStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
		UUID id,
		OrderStatus status,
		String deliveryPartnerName,
		String currency,
		long totalCents,
		Instant createdAt,
		List<OrderItemResponse> items) {
}
