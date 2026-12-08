package org.example.projeto.support.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "support_messages")
public class SupportMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", length = 128)
    private String customerId;

    @Column(length = 255)
    private String email;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SupportMessageStatus status;

    @Enumerated(EnumType.STRING)
    @Column(length = 64)
    private SupportCategory category;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private SupportPriority priority;

    @Column(name = "suggested_reply", columnDefinition = "TEXT")
    private String suggestedReply;

    @Column(name = "raw_ai_response", columnDefinition = "TEXT")
    private String rawAiResponse;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SupportMessage() {
    }

    public SupportMessage(String customerId, String email, String subject, String message) {
        this.customerId = customerId;
        this.email = email;
        this.subject = subject;
        this.message = message;
        this.status = SupportMessageStatus.PENDING_CLASSIFICATION;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getEmail() {
        return email;
    }

    public String getSubject() {
        return subject;
    }

    public String getMessage() {
        return message;
    }

    public SupportMessageStatus getStatus() {
        return status;
    }

    public SupportCategory getCategory() {
        return category;
    }

    public SupportPriority getPriority() {
        return priority;
    }

    public String getSuggestedReply() {
        return suggestedReply;
    }

    public String getRawAiResponse() {
        return rawAiResponse;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public boolean canReclassify() {
        return status == SupportMessageStatus.PENDING_CLASSIFICATION
                || status == SupportMessageStatus.NEEDS_REVIEW;
    }

    /** IA indisponível/timeout — mantém a mensagem, sem classificação. */
    public void markPendingClassification(String rawAiResponse) {
        this.status = SupportMessageStatus.PENDING_CLASSIFICATION;
        this.category = null;
        this.priority = null;
        this.suggestedReply = null;
        this.rawAiResponse = rawAiResponse;
        touch();
    }

    /** Resposta da IA inválida / fora do schema — precisa revisão humana. */
    public void markNeedsReview(String rawAiResponse) {
        this.status = SupportMessageStatus.NEEDS_REVIEW;
        this.category = null;
        this.priority = null;
        this.suggestedReply = null;
        this.rawAiResponse = rawAiResponse;
        touch();
    }

    public void markClassified(
            SupportCategory category,
            SupportPriority priority,
            String suggestedReply,
            String rawAiResponse
    ) {
        this.status = SupportMessageStatus.CLASSIFIED;
        this.category = category;
        this.priority = priority;
        this.suggestedReply = suggestedReply;
        this.rawAiResponse = rawAiResponse;
        touch();
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }
}
