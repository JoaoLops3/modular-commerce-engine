package org.example.projeto.inventory.infrastructure;

import org.example.projeto.inventory.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySku(String sku);

    /**
     * Baixa atômica: só debita se houver estoque suficiente.
     * Retorna 1 se debitou, 0 se estoque insuficiente (ou produto sumiu).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Product p
            SET p.stockQuantity = p.stockQuantity - :quantity,
                p.updatedAt = CURRENT_TIMESTAMP
            WHERE p.id = :productId
              AND p.stockQuantity >= :quantity
            """)
    int debitStock(@Param("productId") Long productId, @Param("quantity") int quantity);
}
