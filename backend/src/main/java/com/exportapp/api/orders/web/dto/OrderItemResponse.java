package com.exportapp.api.orders.web.dto;

public record OrderItemResponse(
		int quantity,
		long snapshotPriceCents,
		long lineTotalCents,
		SnapshotSpecs specs) {
}
