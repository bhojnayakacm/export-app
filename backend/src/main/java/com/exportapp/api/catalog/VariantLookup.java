package com.exportapp.api.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public catalog lookup for other modules (orders). Returns immutable
 * order-ready projections — only variants of active products qualify.
 */
@Service
public class VariantLookup {

	public record OrderableVariant(
			long id,
			UUID publicId,
			String productName,
			String categoryName,
			int widthMm,
			int heightMm,
			int thicknessMm,
			Finish finish,
			long basePriceCents,
			String currency) {
	}

	private final ProductVariantRepository variantRepository;

	VariantLookup(ProductVariantRepository variantRepository) {
		this.variantRepository = variantRepository;
	}

	@Transactional(readOnly = true)
	public List<OrderableVariant> findOrderableByPublicIds(Collection<UUID> publicIds) {
		return variantRepository.findAllOrderableByPublicIds(publicIds).stream()
				.map(variant -> new OrderableVariant(
						variant.getId(),
						variant.getPublicId(),
						variant.getProduct().getName(),
						variant.getProduct().getCategory().getName(),
						variant.getWidthMm(),
						variant.getHeightMm(),
						variant.getThicknessMm(),
						variant.getFinish(),
						variant.getBasePriceCents(),
						variant.getCurrency()))
				.toList();
	}

}
