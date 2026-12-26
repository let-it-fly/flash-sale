package io.github.letitfly.backend.catalog.internal.repository;

import io.github.letitfly.backend.catalog.internal.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
