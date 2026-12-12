package io.github.letitfly.backend.catalog.internal.service;

import io.github.letitfly.backend.catalog.ProductNotFoundException;
import io.github.letitfly.backend.catalog.internal.dto.ProductResponse;
import io.github.letitfly.backend.catalog.internal.mapper.ProductMapper;
import io.github.letitfly.backend.catalog.internal.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {
    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    public Page<ProductResponse> getProducts(Pageable pageable) {
        return productRepository.findAll(pageable).map(productMapper::toResponse);
    }

    public ProductResponse getProductById(Long id) {
        return productRepository.findById(id)
                .map(productMapper::toResponse)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }
}
