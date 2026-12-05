package kz.aitu.orders.catalog.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kz.aitu.orders.catalog.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/products")
@Tag(name = "Catalog administration", description = "Role-protected inventory operations")
@SecurityRequirement(name = "bearerAuth")
public class ProductAdminController {
    private final ProductService products;

    public ProductAdminController(ProductService products) {
        this.products = products;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a product")
    public ProductResponse create(@Valid @RequestBody ProductCreateRequest request) {
        return ProductResponse.from(products.create(
                request.sku(), request.name(), request.description(), request.price(), request.stock()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update product details")
    public ProductResponse update(@PathVariable UUID id, @Valid @RequestBody ProductUpdateRequest request) {
        return ProductResponse.from(products.update(
                id, request.name(), request.description(), request.price(), request.active()));
    }

    @PostMapping("/{id}/stock")
    @Operation(summary = "Add available stock")
    public ProductResponse restock(@PathVariable UUID id, @Valid @RequestBody StockAdjustmentRequest request) {
        return ProductResponse.from(products.addStock(id, request.quantity()));
    }
}

