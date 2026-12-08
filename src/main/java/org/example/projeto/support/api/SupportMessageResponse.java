package org.example.projeto.support.api;

import java.time.Instant;
import org.example.projeto.support.domain.SupportCategory;
import org.example.projeto.support.domain.SupportMessage;
import org.example.projeto.support.domain.SupportMessageStatus;
import org.example.projeto.support.domain.SupportPriority;

public record SupportMessageResponse(
        Long id,
        String customerId,
        String email,
        String subject,
        String message,
        SupportMessageStatus status,
        SupportCategory category,
        SupportPriority priority,
        String suggestedReply,
        Instant createdAt,
        Instant updatedAt
) {
    public static SupportMessageResponse from(SupportMessage entity) {
        return new SupportMessageResponse(
                entity.getId(),
                entity.getCustomerId(),
                entity.getEmail(),
                entity.getSubject(),
                entity.getMessage(),
                entity.getStatus(),
                entity.getCategory(),
                entity.getPriority(),
                entity.getSuggestedReply(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
