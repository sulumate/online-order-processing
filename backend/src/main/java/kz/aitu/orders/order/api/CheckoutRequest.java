package kz.aitu.orders.order.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CheckoutRequest(
        @NotEmpty @Size(max = 20) List<@Valid CheckoutItemRequest> items,
        @NotBlank @Size(max = 80) String shippingCity,
        @NotBlank @Size(min = 8, max = 240) String shippingAddress,
        @NotBlank @Size(max = 100) String paymentToken
) {
}
