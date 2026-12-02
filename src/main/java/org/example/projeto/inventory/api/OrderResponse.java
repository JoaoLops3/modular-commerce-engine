package org.example.projeto.inventory.api;

import java.time.Instant;
import java.util.List;
import org.example.projeto.inventory.domain.Order;
import org.example.projeto.inventory.domain.OrderStatus;

public record OrderResponse(
        Long id,
        OrderStatus status,
        Instant createdAt,
        List<OrderItemResponse> items
) {
    public record OrderItemResponse(Long productId, int quantity) {
    }

    public static OrderResponse from(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(item.getProductId(), item.getQuantity()))
                .toList();
        return new OrderResponse(order.getId(), order.getStatus(), order.getCreatedAt(), items);
    }
}
