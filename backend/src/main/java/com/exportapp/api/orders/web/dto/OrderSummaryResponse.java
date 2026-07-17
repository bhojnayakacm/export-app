package com.exportapp.api.orders.web.dto;

import com.exportapp.api.orders.Order;
import com.exportapp.api.orders.OrderStatus;
import java.time.Instant;
import java.util.UUID;

public record OrderSummaryResponse(
		UUID id,
		OrderStatus status,
		String deliveryPartnerName,
		String currency,
		long totalCents,
		Instant createdAt) {

	public static OrderSummaryResponse from(Order order) {
		return new OrderSummaryResponse(order.getPublicId(), order.getStatus(),
				order.getDeliveryPartnerName(), order.getCurrency(), order.getTotalCents(),
				order.getCreatedAt());
	}

}
