package io.github.letitfly.backend.catalog.internal.mapper;

import io.github.letitfly.backend.catalog.internal.dto.ProductResponse;
import io.github.letitfly.backend.catalog.internal.entity.Product;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProductMapper {
    ProductResponse toResponse(Product product);
}
