package kz.aitu.orders.catalog.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import kz.aitu.orders.catalog.ProductService;
import kz.aitu.orders.common.PageResponse;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Catalog", description = "Public product catalog")
public class ProductController {
    private final ProductService products;

    public ProductController(ProductService products) {
        this.products = products;
    }

    @GetMapping
    @Operation(summary = "Browse active products")
    public PageResponse<ProductResponse> list(
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size
    ) {
        return PageResponse.from(products.listActive(query, page, size).map(ProductResponse::from));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one active product")
    public ProductResponse get(@PathVariable UUID id) {
        return ProductResponse.from(products.getActive(id));
    }
}

