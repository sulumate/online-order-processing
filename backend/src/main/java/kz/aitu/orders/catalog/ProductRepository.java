package kz.aitu.orders.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {
    @Query("""
            select product from Product product
            where product.active = true
              and (:query = ''
                or lower(product.name) like lower(concat('%', :query, '%'))
                or lower(product.sku) like lower(concat('%', :query, '%')))
            """)
    Page<Product> searchActive(@Param("query") String query, Pageable pageable);

    Optional<Product> findByIdAndActiveTrue(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select product from Product product where product.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") UUID id);

    boolean existsBySkuIgnoreCase(String sku);
}

