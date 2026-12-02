package org.example.projeto.inventory.application;

import java.util.List;

public record PlaceOrderCommand(List<OrderLine> items) {

    public record OrderLine(Long productId, int quantity) {
    }
}
