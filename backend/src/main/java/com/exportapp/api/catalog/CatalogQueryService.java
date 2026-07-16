package com.exportapp.api.catalog;

import com.exportapp.api.catalog.ProductVariantRepository.VariantAggregateRow;
import com.exportapp.api.catalog.web.dto.PriceDto;
import com.exportapp.api.catalog.web.dto.CategoryResponse;
import com.exportapp.api.catalog.web.dto.ProductDetailResponse;
import com.exportapp.api.catalog.web.dto.ProductListResponse;
import com.exportapp.api.catalog.web.dto.ProductSummary;
import com.exportapp.api.catalog.web.dto.VariantResponse;
import com.exportapp.api.common.error.ResourceNotFoundException;
import com.exportapp.api.common.security.AuthenticatedPrincipal;
import com.exportapp.api.identity.OrganizationDirectory;
import com.exportapp.api.identity.OrganizationType;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Buyer-facing catalog reads. Central business rule: every caller may browse
 * the catalog, but {@code base_price_cents} is only serialized for callers
 * whose organization is currently APPROVED (checked against the database, not
 * the token — approval must take effect without re-login). Exporter staff
 * always see prices.
 */
@Service
public class CatalogQueryService {

	static final int MAX_PAGE_SIZE = 100;

	private final ProductRepository productRepository;
	private final ProductVariantRepository variantRepository;
	private final CategoryRepository categoryRepository;
	private final OrganizationDirectory organizationDirectory;

	CatalogQueryService(ProductRepository productRepository, ProductVariantRepository variantRepository,
			CategoryRepository categoryRepository, OrganizationDirectory organizationDirectory) {
		this.productRepository = productRepository;
		this.variantRepository = variantRepository;
		this.categoryRepository = categoryRepository;
		this.organizationDirectory = organizationDirectory;
	}

	@Transactional(readOnly = true)
	public List<CategoryResponse> listCategories() {
		return categoryRepository.findAllByOrderByNameAsc().stream().map(CategoryResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public ProductListResponse listProducts(AuthenticatedPrincipal principal, UUID categoryId, int page,
			int size) {
		boolean pricingVisible = pricingVisibleFor(principal);
		Page<Product> products = findActiveProducts(categoryId, pageRequest(page, size));
		return toListResponse(products, pricingVisible);
	}

	/** Admin listing: includes inactive products, prices always visible. */
	@Transactional(readOnly = true)
	public ProductListResponse listProductsForAdmin(UUID categoryId, int page, int size) {
		Pageable pageable = pageRequest(page, size);
		Page<Product> products = categoryId == null
				? productRepository.findAllBy(pageable)
				: productRepository.findAllByCategory_PublicId(categoryId, pageable);
		return toListResponse(products, true);
	}

	@Transactional(readOnly = true)
	public ProductDetailResponse productDetail(AuthenticatedPrincipal principal, UUID publicId) {
		boolean exporter = isExporter(principal);
		Product product = (exporter
				? productRepository.findByPublicId(publicId)
				: productRepository.findByPublicIdAndActiveTrue(publicId))
				.orElseThrow(() -> new ResourceNotFoundException("Product not found."));
		boolean pricingVisible = exporter || pricingVisibleFor(principal);
		List<VariantResponse> variants = variantRepository
				.findAllByProductIdOrderByThicknessMmAscWidthMmAscHeightMmAscFinishAsc(product.getId())
				.stream()
				.map(variant -> VariantResponse.from(variant, pricingVisible))
				.toList();
		return ProductDetailResponse.from(product, variants, pricingVisible);
	}

	private Page<Product> findActiveProducts(UUID categoryId, Pageable pageable) {
		return categoryId == null
				? productRepository.findAllByActiveTrue(pageable)
				: productRepository.findAllByActiveTrueAndCategory_PublicId(categoryId, pageable);
	}

	private ProductListResponse toListResponse(Page<Product> products, boolean pricingVisible) {
		List<Long> productIds = products.getContent().stream().map(Product::getId).toList();
		Map<Long, VariantAggregateRow> aggregates = productIds.isEmpty()
				? Map.of()
				: variantRepository.aggregateByProductIds(productIds).stream()
						.collect(Collectors.toMap(VariantAggregateRow::getProductId, Function.identity()));

		List<ProductSummary> items = products.getContent().stream().map(product -> {
			VariantAggregateRow aggregate = aggregates.get(product.getId());
			long variantCount = aggregate == null ? 0 : aggregate.getVariantCount();
			PriceDto fromPrice = (pricingVisible && aggregate != null && aggregate.getMinPriceCents() != null)
					? new PriceDto(aggregate.getMinPriceCents(), aggregate.getCurrency())
					: null;
			return ProductSummary.from(product, variantCount, fromPrice);
		}).toList();

		return new ProductListResponse(items, products.getNumber(), products.getSize(),
				products.getTotalElements(), products.getTotalPages(), pricingVisible);
	}

	private boolean pricingVisibleFor(AuthenticatedPrincipal principal) {
		return isExporter(principal) || organizationDirectory.isApproved(principal.organizationId());
	}

	private static boolean isExporter(AuthenticatedPrincipal principal) {
		return OrganizationType.EXPORTER.name().equals(principal.organizationType());
	}

	private static Pageable pageRequest(int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
		return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "name"));
	}

}
