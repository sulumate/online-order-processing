package kz.aitu.orders.catalog.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductCreateRequest(
        @NotBlank @Size(max = 40) @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9_-]*") String sku,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 800) String description,
        @NotNull @DecimalMin(value = "0.01") BigDecimal price,
        @Min(0) int stock
) {
}

