package com.exportapp.api.catalog.web.dto;

import com.exportapp.api.catalog.Finish;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/** Dimensions are millimetres only — inches are always derived, never submitted. */
public record VariantRequest(
		@NotNull @Positive Integer widthMm,
		@NotNull @Positive Integer heightMm,
		@NotNull @Positive Integer thicknessMm,
		@NotNull Finish finish,
		@NotNull @PositiveOrZero Long basePriceCents,
		@NotBlank @Pattern(regexp = "^[A-Z]{3}$", message = "must be an ISO-4217 code") String currency) {
}
