package com.exportapp.api.ledger.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SettlementRequest(
		@NotNull @Positive Long amountCents,
		@NotBlank @Size(max = 120) String referenceNote) {
}
