package com.exportapp.api.orders.web.dto;

import com.exportapp.api.orders.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(@NotNull OrderStatus status) {
}
