package org.example.projeto.inventory.application;

public record CreateProductCommand(String sku, String name, int stockQuantity) {
}
