package com.exportapp.api.orders.web.dto;

import com.exportapp.api.orders.Order;
import com.exportapp.api.orders.OrderStatus;
import java.time.Instant;
import java.util.UUID;

/** Partner-console view of an assigned order. */
public record PartnerOrderSummary(
		UUID id,
		OrderStatus status,
		String buyerName,
		String currency,
		long totalCents,
		long itemCount,
		Instant createdAt) {

	public static PartnerOrderSummary from(Order order, String buyerName, long itemCount) {
		return new PartnerOrderSummary(order.getPublicId(), order.getStatus(), buyerName,
				order.getCurrency(), order.getTotalCents(), itemCount, order.getCreatedAt());
	}

}
