package org.example.projeto.support.application;

import java.util.Optional;
import org.example.projeto.support.domain.SupportCategory;
import org.example.projeto.support.domain.SupportPriority;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Valida o JSON da IA contra o schema rígido (enums fixos no código).
 */
@Component
public class SupportClassificationParser {

    private final JsonMapper jsonMapper;

    public SupportClassificationParser(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public Optional<StructuredClassification> parse(String rawAiResponse) {
        if (rawAiResponse == null || rawAiResponse.isBlank()) {
            return Optional.empty();
        }
        try {
            JsonNode root = jsonMapper.readTree(rawAiResponse);
            Optional<SupportCategory> category = SupportCategory.parseStrict(text(root, "category"));
            Optional<SupportPriority> priority = SupportPriority.parseStrict(text(root, "priority"));
            String suggestedReply = text(root, "suggestedReply");
            if (category.isEmpty() || priority.isEmpty()
                    || suggestedReply == null || suggestedReply.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(new StructuredClassification(
                    category.get(),
                    priority.get(),
                    suggestedReply.trim()
            ));
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    private static String text(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            return null;
        }
        return node.asText(null);
    }
}
