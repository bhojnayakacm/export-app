package com.exportapp.api.catalog.web;

import com.exportapp.api.catalog.CatalogQueryService;
import com.exportapp.api.catalog.web.dto.CategoryResponse;
import com.exportapp.api.catalog.web.dto.ProductDetailResponse;
import com.exportapp.api.catalog.web.dto.ProductListResponse;
import com.exportapp.api.common.security.AuthenticatedPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Catalog browsing for every authenticated platform user. Prices are included
 * only for approved organizations (and exporter staff) — see
 * {@link CatalogQueryService}.
 */
@RestController
@RequestMapping("/api/v1/catalog")
@Tag(name = "Catalog", description = "Browse categories, products and variant matrices")
class CatalogController {

	private final CatalogQueryService catalogQueryService;

	CatalogController(CatalogQueryService catalogQueryService) {
		this.catalogQueryService = catalogQueryService;
	}

	@Operation(summary = "List material categories")
	@GetMapping("/categories")
	List<CategoryResponse> categories() {
		return catalogQueryService.listCategories();
	}

	@Operation(summary = "Page through active products, optionally by category")
	@GetMapping("/products")
	ProductListResponse products(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(required = false) UUID categoryId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "24") int size) {
		return catalogQueryService.listProducts(AuthenticatedPrincipal.from(jwt), categoryId, page, size);
	}

	@Operation(summary = "Product detail with the full variant matrix")
	@GetMapping("/products/{publicId}")
	ProductDetailResponse productDetail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID publicId) {
		return catalogQueryService.productDetail(AuthenticatedPrincipal.from(jwt), publicId);
	}

}
