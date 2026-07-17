package com.exportapp.api.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

	List<ProductVariant> findAllByProductIdOrderByThicknessMmAscWidthMmAscHeightMmAscFinishAsc(Long productId);

	Optional<ProductVariant> findByPublicId(UUID publicId);

	boolean existsByProductIdAndWidthMmAndHeightMmAndThicknessMmAndFinish(Long productId, int widthMm,
			int heightMm, int thicknessMm, Finish finish);

	/** Order-eligible variants: product (and its category) fetched, active products only. */
	@Query("""
			select v from ProductVariant v
			join fetch v.product p
			join fetch p.category
			where v.publicId in :publicIds and p.active = true
			""")
	List<ProductVariant> findAllOrderableByPublicIds(Collection<UUID> publicIds);

	/** Per-product variant count and lowest price, for lean catalog list cards. */
	@Query("""
			select v.product.id as productId, count(v) as variantCount,
			       min(v.basePriceCents) as minPriceCents, min(v.currency) as currency
			from ProductVariant v
			where v.product.id in :productIds
			group by v.product.id
			""")
	List<VariantAggregateRow> aggregateByProductIds(Collection<Long> productIds);

	interface VariantAggregateRow {

		Long getProductId();

		long getVariantCount();

		Long getMinPriceCents();

		String getCurrency();

	}

}
