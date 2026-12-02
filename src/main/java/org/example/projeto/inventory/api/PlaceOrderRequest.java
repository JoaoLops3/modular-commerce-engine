package org.example.projeto.inventory.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record PlaceOrderRequest(
        @NotEmpty(message = "items não pode ser vazio")
        @Valid
        List<OrderItemRequest> items
) {
    public record OrderItemRequest(
            @NotNull(message = "productId é obrigatório")
            Long productId,

            @Positive(message = "quantity deve ser maior que zero")
            int quantity
    ) {
    }
}
