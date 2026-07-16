package com.exportapp.api.catalog.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ProductRequest(
		@NotNull UUID categoryId,
		@NotBlank @Size(min = 2, max = 200) String name,
		@Size(max = 1024) String baseImageUrl,
		@NotNull Boolean isActive) {
}
