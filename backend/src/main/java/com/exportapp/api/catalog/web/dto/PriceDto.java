package com.exportapp.api.catalog.web.dto;

/** Money in integer minor units (cents) with its ISO-4217 currency code. */
public record PriceDto(long amountCents, String currency) {
}
