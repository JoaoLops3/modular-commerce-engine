package org.example.projeto.support.application;

public record CreateSupportMessageCommand(
        String customerId,
        String email,
        String subject,
        String message
) {
}
