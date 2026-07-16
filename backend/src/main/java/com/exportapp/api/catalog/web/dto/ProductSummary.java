package com.exportapp.api.catalog.web.dto;

import com.exportapp.api.catalog.Product;
import java.util.UUID;

/** Lean list-view projection for the (potentially massive) catalog grid. */
public record ProductSummary(
		UUID id,
		String name,
		String baseImageUrl,
		UUID categoryId,
		String categoryName,
		boolean isActive,
		long variantCount,
		PriceDto fromPrice) {

	public static ProductSummary from(Product product, long variantCount, PriceDto fromPrice) {
		return new ProductSummary(product.getPublicId(), product.getName(), product.getBaseImageUrl(),
				product.getCategory().getPublicId(), product.getCategory().getName(), product.isActive(),
				variantCount, fromPrice);
	}

}
