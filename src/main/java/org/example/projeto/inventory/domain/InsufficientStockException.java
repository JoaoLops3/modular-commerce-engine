package org.example.projeto.inventory.domain;

/**
 * Estoque insuficiente para a quantidade solicitada — mapeada para HTTP 409.
 */
public class InsufficientStockException extends RuntimeException {

    private final Long productId;
    private final int requestedQuantity;

    public InsufficientStockException(Long productId, int requestedQuantity) {
        super("Estoque insuficiente para o produto " + productId
                + " (quantidade solicitada: " + requestedQuantity + ")");
        this.productId = productId;
        this.requestedQuantity = requestedQuantity;
    }

    public Long getProductId() {
        return productId;
    }

    public int getRequestedQuantity() {
        return requestedQuantity;
    }
}
