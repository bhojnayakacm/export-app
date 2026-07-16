package com.exportapp.api.catalog.web;

import com.exportapp.api.catalog.CatalogAdminService;
import com.exportapp.api.catalog.CatalogQueryService;
import com.exportapp.api.catalog.web.dto.CategoryAdminResponse;
import com.exportapp.api.catalog.web.dto.CategoryRequest;
import com.exportapp.api.catalog.web.dto.ProductDetailResponse;
import com.exportapp.api.catalog.web.dto.ProductListResponse;
import com.exportapp.api.catalog.web.dto.ProductRequest;
import com.exportapp.api.catalog.web.dto.VariantRequest;
import com.exportapp.api.catalog.web.dto.VariantResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Catalog management — exporter staff only. */
@RestController
@RequestMapping("/api/v1/admin/catalog")
@PreAuthorize("hasAuthority('ORG_TYPE_EXPORTER')")
@Tag(name = "Admin · Catalog", description = "Manage categories, products and variants (exporter staff only)")
class CatalogAdminController {

	private final CatalogAdminService catalogAdminService;
	private final CatalogQueryService catalogQueryService;

	CatalogAdminController(CatalogAdminService catalogAdminService,
			CatalogQueryService catalogQueryService) {
		this.catalogAdminService = catalogAdminService;
		this.catalogQueryService = catalogQueryService;
	}

	// --- Categories -------------------------------------------------------

	@Operation(summary = "Create a material category")
	@PostMapping("/categories")
	@ResponseStatus(HttpStatus.CREATED)
	CategoryAdminResponse createCategory(@Valid @RequestBody CategoryRequest request) {
		return catalogAdminService.createCategory(request);
	}

	@Operation(summary = "List categories including internal coordinator routing")
	@GetMapping("/categories")
	List<CategoryAdminResponse> listCategories() {
		return catalogAdminService.listCategories();
	}

	@Operation(summary = "Update a category")
	@PutMapping("/categories/{publicId}")
	CategoryAdminResponse updateCategory(@PathVariable UUID publicId,
			@Valid @RequestBody CategoryRequest request) {
		return catalogAdminService.updateCategory(publicId, request);
	}

	@Operation(summary = "Delete an empty category")
	@DeleteMapping("/categories/{publicId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void deleteCategory(@PathVariable UUID publicId) {
		catalogAdminService.deleteCategory(publicId);
	}

	// --- Products ---------------------------------------------------------

	@Operation(summary = "Page through all products including inactive ones")
	@GetMapping("/products")
	ProductListResponse listProducts(
			@RequestParam(required = false) UUID categoryId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "24") int size) {
		return catalogQueryService.listProductsForAdmin(categoryId, page, size);
	}

	@Operation(summary = "Create a product")
	@PostMapping("/products")
	@ResponseStatus(HttpStatus.CREATED)
	ProductDetailResponse createProduct(@Valid @RequestBody ProductRequest request) {
		return catalogAdminService.createProduct(request);
	}

	@Operation(summary = "Update a product (category, name, image, active flag)")
	@PutMapping("/products/{publicId}")
	ProductDetailResponse updateProduct(@PathVariable UUID publicId,
			@Valid @RequestBody ProductRequest request) {
		return catalogAdminService.updateProduct(publicId, request);
	}

	@Operation(summary = "Delete a product and its variants")
	@DeleteMapping("/products/{publicId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void deleteProduct(@PathVariable UUID publicId) {
		catalogAdminService.deleteProduct(publicId);
	}

	// --- Variants ---------------------------------------------------------

	@Operation(summary = "Add a variant (dimensions in mm; inches are derived)")
	@PostMapping("/products/{productPublicId}/variants")
	@ResponseStatus(HttpStatus.CREATED)
	VariantResponse addVariant(@PathVariable UUID productPublicId,
			@Valid @RequestBody VariantRequest request) {
		return catalogAdminService.addVariant(productPublicId, request);
	}

	@Operation(summary = "Update a variant")
	@PutMapping("/variants/{publicId}")
	VariantResponse updateVariant(@PathVariable UUID publicId, @Valid @RequestBody VariantRequest request) {
		return catalogAdminService.updateVariant(publicId, request);
	}

	@Operation(summary = "Delete a variant")
	@DeleteMapping("/variants/{publicId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void deleteVariant(@PathVariable UUID publicId) {
		catalogAdminService.deleteVariant(publicId);
	}

}
