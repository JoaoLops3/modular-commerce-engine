package org.example.projeto.inventory.domain;

/** Produto inexistente — mapeada para HTTP 404. */
public class ProductNotFoundException extends RuntimeException {

    private final Long productId;

    public ProductNotFoundException(Long productId) {
        super("Produto não encontrado: " + productId);
        this.productId = productId;
    }

    public Long getProductId() {
        return productId;
    }
}
