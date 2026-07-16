package com.exportapp.api.catalog.web.dto;

import com.exportapp.api.catalog.Finish;
import com.exportapp.api.catalog.ProductVariant;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * A sellable variant. {@code price} is null when the caller's organization is
 * not yet approved — pricing is stripped server-side, never client-side.
 */
public record VariantResponse(
		UUID id,
		int widthMm,
		int heightMm,
		BigDecimal widthInches,
		BigDecimal heightInches,
		int thicknessMm,
		Finish finish,
		PriceDto price) {

	public static VariantResponse from(ProductVariant variant, boolean includePrice) {
		return new VariantResponse(
				variant.getPublicId(),
				variant.getWidthMm(),
				variant.getHeightMm(),
				ProductVariant.toInches(variant.getWidthMm()),
				ProductVariant.toInches(variant.getHeightMm()),
				variant.getThicknessMm(),
				variant.getFinish(),
				includePrice ? new PriceDto(variant.getBasePriceCents(), variant.getCurrency()) : null);
	}

}
