package com.exportapp.api.catalog;

import com.exportapp.api.catalog.web.dto.CategoryAdminResponse;
import com.exportapp.api.catalog.web.dto.CategoryRequest;
import com.exportapp.api.catalog.web.dto.ProductDetailResponse;
import com.exportapp.api.catalog.web.dto.ProductRequest;
import com.exportapp.api.catalog.web.dto.VariantRequest;
import com.exportapp.api.catalog.web.dto.VariantResponse;
import com.exportapp.api.common.error.DuplicateFieldException;
import com.exportapp.api.common.error.InvalidStateException;
import com.exportapp.api.common.error.ResourceNotFoundException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Catalog management for exporter staff. Authorization is enforced at the
 * controller (ORG_TYPE_EXPORTER); this service owns the invariants.
 */
@Service
public class CatalogAdminService {

	private final CategoryRepository categoryRepository;
	private final ProductRepository productRepository;
	private final ProductVariantRepository variantRepository;

	CatalogAdminService(CategoryRepository categoryRepository, ProductRepository productRepository,
			ProductVariantRepository variantRepository) {
		this.categoryRepository = categoryRepository;
		this.productRepository = productRepository;
		this.variantRepository = variantRepository;
	}

	// --- Categories -------------------------------------------------------

	@Transactional
	public CategoryAdminResponse createCategory(CategoryRequest request) {
		String name = request.name().trim();
		if (categoryRepository.existsByName(name)) {
			throw new DuplicateFieldException("name", "A category with this name already exists.");
		}
		Category category = categoryRepository
				.save(new Category(name, trimmedOrNull(request.description()), request.coordinatorEmail().trim()));
		return CategoryAdminResponse.from(category);
	}

	@Transactional(readOnly = true)
	public List<CategoryAdminResponse> listCategories() {
		return categoryRepository.findAllByOrderByNameAsc().stream()
				.map(CategoryAdminResponse::from)
				.toList();
	}

	@Transactional
	public CategoryAdminResponse updateCategory(UUID publicId, CategoryRequest request) {
		Category category = requireCategory(publicId);
		String name = request.name().trim();
		if (!category.getName().equals(name) && categoryRepository.existsByName(name)) {
			throw new DuplicateFieldException("name", "A category with this name already exists.");
		}
		category.update(name, trimmedOrNull(request.description()), request.coordinatorEmail().trim());
		return CategoryAdminResponse.from(category);
	}

	@Transactional
	public void deleteCategory(UUID publicId) {
		Category category = requireCategory(publicId);
		if (productRepository.existsByCategoryId(category.getId())) {
			throw new InvalidStateException("Category still has products; move or delete them first.");
		}
		categoryRepository.delete(category);
	}

	// --- Products ---------------------------------------------------------

	@Transactional
	public ProductDetailResponse createProduct(ProductRequest request) {
		Category category = requireCategory(request.categoryId());
		String name = request.name().trim();
		if (productRepository.existsByCategoryIdAndName(category.getId(), name)) {
			throw new DuplicateFieldException("name", "This category already has a product with this name.");
		}
		Product product = productRepository
				.save(new Product(category, name, trimmedOrNull(request.baseImageUrl()), request.isActive()));
		return ProductDetailResponse.from(product, List.of(), true);
	}

	@Transactional
	public ProductDetailResponse updateProduct(UUID publicId, ProductRequest request) {
		Product product = requireProduct(publicId);
		Category category = requireCategory(request.categoryId());
		String name = request.name().trim();
		boolean nameTaken = (!product.getName().equals(name)
				|| !product.getCategory().getId().equals(category.getId()))
				&& productRepository.existsByCategoryIdAndName(category.getId(), name);
		if (nameTaken) {
			throw new DuplicateFieldException("name", "This category already has a product with this name.");
		}
		product.update(category, name, trimmedOrNull(request.baseImageUrl()), request.isActive());
		return ProductDetailResponse.from(product, variantResponses(product), true);
	}

	@Transactional
	public void deleteProduct(UUID publicId) {
		// Variants go with the product (ON DELETE CASCADE).
		productRepository.delete(requireProduct(publicId));
	}

	// --- Variants ---------------------------------------------------------

	@Transactional
	public VariantResponse addVariant(UUID productPublicId, VariantRequest request) {
		Product product = requireProduct(productPublicId);
		ensureCombinationIsFree(product, request);
		ProductVariant variant = variantRepository.save(new ProductVariant(product, request.widthMm(),
				request.heightMm(), request.thicknessMm(), request.finish(), request.basePriceCents(),
				request.currency()));
		return VariantResponse.from(variant, true);
	}

	@Transactional
	public VariantResponse updateVariant(UUID publicId, VariantRequest request) {
		ProductVariant variant = variantRepository.findByPublicId(publicId)
				.orElseThrow(() -> new ResourceNotFoundException("Variant not found."));
		boolean sameCombination = variant.getWidthMm() == request.widthMm()
				&& variant.getHeightMm() == request.heightMm()
				&& variant.getThicknessMm() == request.thicknessMm()
				&& variant.getFinish() == request.finish();
		if (!sameCombination) {
			ensureCombinationIsFree(variant.getProduct(), request);
		}
		variant.update(request.widthMm(), request.heightMm(), request.thicknessMm(), request.finish(),
				request.basePriceCents(), request.currency());
		return VariantResponse.from(variant, true);
	}

	@Transactional
	public void deleteVariant(UUID publicId) {
		ProductVariant variant = variantRepository.findByPublicId(publicId)
				.orElseThrow(() -> new ResourceNotFoundException("Variant not found."));
		variantRepository.delete(variant);
	}

	private void ensureCombinationIsFree(Product product, VariantRequest request) {
		boolean exists = variantRepository.existsByProductIdAndWidthMmAndHeightMmAndThicknessMmAndFinish(
				product.getId(), request.widthMm(), request.heightMm(), request.thicknessMm(),
				request.finish());
		if (exists) {
			throw new DuplicateFieldException("variant",
					"This product already has a variant with these dimensions and finish.");
		}
	}

	private List<VariantResponse> variantResponses(Product product) {
		return variantRepository
				.findAllByProductIdOrderByThicknessMmAscWidthMmAscHeightMmAscFinishAsc(product.getId())
				.stream()
				.map(variant -> VariantResponse.from(variant, true))
				.toList();
	}

	private Category requireCategory(UUID publicId) {
		return categoryRepository.findByPublicId(publicId)
				.orElseThrow(() -> new ResourceNotFoundException("Category not found."));
	}

	private Product requireProduct(UUID publicId) {
		return productRepository.findByPublicId(publicId)
				.orElseThrow(() -> new ResourceNotFoundException("Product not found."));
	}

	private static String trimmedOrNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

}
