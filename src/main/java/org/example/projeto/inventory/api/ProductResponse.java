package org.example.projeto.inventory.api;

import org.example.projeto.inventory.domain.Product;

public record ProductResponse(Long id, String sku, String name, int stockQuantity) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getStockQuantity()
        );
    }
}
