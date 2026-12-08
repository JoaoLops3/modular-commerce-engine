package org.example.projeto.support.application;

import org.example.projeto.support.domain.SupportCategory;
import org.example.projeto.support.domain.SupportPriority;

public record StructuredClassification(
        SupportCategory category,
        SupportPriority priority,
        String suggestedReply
) {
}
