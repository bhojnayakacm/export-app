package com.exportapp.api.catalog.web.dto;

import java.util.List;

public record ProductListResponse(
		List<ProductSummary> items,
		int page,
		int size,
		long totalItems,
		int totalPages,
		boolean pricingVisible) {
}
