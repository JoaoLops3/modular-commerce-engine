package org.example.projeto.support.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSupportMessageRequest(
        @Size(max = 128, message = "customerId deve ter no máximo 128 caracteres")
        String customerId,

        @Email(message = "email inválido")
        @Size(max = 255, message = "email deve ter no máximo 255 caracteres")
        String email,

        @NotBlank(message = "subject é obrigatório")
        @Size(max = 255, message = "subject deve ter no máximo 255 caracteres")
        String subject,

        @NotBlank(message = "message é obrigatório")
        @Size(max = 10_000, message = "message deve ter no máximo 10000 caracteres")
        String message
) {
}
