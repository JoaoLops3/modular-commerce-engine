package org.example.projeto.inventory.infrastructure;

import org.example.projeto.inventory.domain.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {
}
