package com.exportapp.api.catalog.web.dto;

import com.exportapp.api.catalog.Category;
import java.util.UUID;

/** Buyer-facing category view — deliberately excludes the internal coordinator address. */
public record CategoryResponse(UUID id, String name, String description) {

	public static CategoryResponse from(Category category) {
		return new CategoryResponse(category.getPublicId(), category.getName(), category.getDescription());
	}

}
