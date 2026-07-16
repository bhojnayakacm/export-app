package com.exportapp.api.catalog.web.dto;

import com.exportapp.api.catalog.Category;
import java.util.UUID;

public record CategoryAdminResponse(UUID id, String name, String description, String coordinatorEmail) {

	public static CategoryAdminResponse from(Category category) {
		return new CategoryAdminResponse(category.getPublicId(), category.getName(),
				category.getDescription(), category.getCoordinatorEmail());
	}

}
