package com.exportapp.api.orders.web.dto;

import java.math.BigDecimal;

/**
 * Frozen description of what was ordered, stored as JSONB on the order item.
 * Millimetres AND the derived inches are both captured so the historical
 * record stays complete even if derivation rules or the catalog change.
 */
public record SnapshotSpecs(
		String variantId,
		String productName,
		String categoryName,
		int widthMm,
		int heightMm,
		BigDecimal widthInches,
		BigDecimal heightInches,
		int thicknessMm,
		String finish,
		String currency) {
}
