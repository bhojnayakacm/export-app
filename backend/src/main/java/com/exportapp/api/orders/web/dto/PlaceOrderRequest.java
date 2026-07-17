package com.exportapp.api.orders.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record PlaceOrderRequest(
		@NotNull UUID deliveryPartnerId,
		@NotEmpty @Size(max = 100) @Valid List<OrderLine> items) {
}
