package io.github.letitfly.backend.orders.internal.repository;

import io.github.letitfly.backend.orders.internal.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {
}
