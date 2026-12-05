package kz.aitu.orders.catalog;

import kz.aitu.orders.common.NotFoundException;
import kz.aitu.orders.common.ConflictException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ProductService {
    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    public Page<Product> listActive(String query, int page, int size) {
        String normalized = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        PageRequest request = PageRequest.of(page, size, Sort.by(Sort.Order.asc("name")));
        return products.searchActive(normalized, request);
    }

    public Product getActive(UUID id) {
        return products.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NotFoundException("Product", id));
    }

    @Transactional
    public Product create(String sku, String name, String description, java.math.BigDecimal price, int stock) {
        String normalizedSku = sku.strip().toUpperCase(Locale.ROOT);
        if (products.existsBySkuIgnoreCase(normalizedSku)) {
            throw new ConflictException("A product with SKU " + normalizedSku + " already exists");
        }
        return products.save(new Product(normalizedSku, name.strip(), description.strip(), price, stock));
    }

    @Transactional
    public Product update(
            UUID id,
            String name,
            String description,
            java.math.BigDecimal price,
            boolean active
    ) {
        Product product = products.findById(id)
                .orElseThrow(() -> new NotFoundException("Product", id));
        product.changeDetails(name.strip(), description.strip(), price, active);
        return product;
    }

    @Transactional
    public Product addStock(UUID id, int quantity) {
        Product product = products.findById(id)
                .orElseThrow(() -> new NotFoundException("Product", id));
        product.addStock(quantity);
        return product;
    }
}

