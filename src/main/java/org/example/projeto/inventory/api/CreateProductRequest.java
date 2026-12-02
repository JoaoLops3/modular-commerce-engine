package org.example.projeto.inventory.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProductRequest(
        @NotBlank(message = "sku é obrigatório")
        @Size(max = 64, message = "sku deve ter no máximo 64 caracteres")
        String sku,

        @NotBlank(message = "name é obrigatório")
        @Size(max = 255, message = "name deve ter no máximo 255 caracteres")
        String name,

        @Min(value = 0, message = "stockQuantity não pode ser negativo")
        int stockQuantity
) {
}
