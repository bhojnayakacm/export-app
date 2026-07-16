package com.exportapp.api.catalog.web.dto;

import com.exportapp.api.catalog.Product;
import java.util.List;
import java.util.UUID;

public record ProductDetailResponse(
		UUID id,
		String name,
		String baseImageUrl,
		CategoryResponse category,
		boolean isActive,
		boolean pricingVisible,
		List<VariantResponse> variants) {

	public static ProductDetailResponse from(Product product, List<VariantResponse> variants,
			boolean pricingVisible) {
		return new ProductDetailResponse(product.getPublicId(), product.getName(),
				product.getBaseImageUrl(), CategoryResponse.from(product.getCategory()),
				product.isActive(), pricingVisible, variants);
	}

}
