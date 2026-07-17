package com.exportapp.api.orders.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record OrderLine(
		@NotNull UUID variantId,
		@NotNull @Min(1) @Max(500) Integer quantity) {
}
