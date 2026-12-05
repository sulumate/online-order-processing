package kz.aitu.orders.catalog.api;

import jakarta.validation.constraints.Min;

public record StockAdjustmentRequest(@Min(1) int quantity) {
}

