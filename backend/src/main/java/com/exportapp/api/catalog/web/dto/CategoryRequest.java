package com.exportapp.api.catalog.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
		@NotBlank @Size(min = 2, max = 120) String name,
		@Size(max = 2000) String description,
		@NotBlank @Email @Size(max = 254) String coordinatorEmail) {
}
