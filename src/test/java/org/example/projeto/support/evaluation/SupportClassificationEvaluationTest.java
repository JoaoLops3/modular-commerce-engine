package org.example.projeto.support.evaluation;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.util.List;
import org.example.projeto.support.domain.SupportCategory;
import org.example.projeto.support.domain.SupportPriority;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Suite de avaliação offline (~50 fixtures). Excluída do {@code ./mvnw verify} padrão
 * (grupo {@code evaluation}) para não fragilizar nem encarecer o CI.
 */
@Tag("evaluation")
class SupportClassificationEvaluationTest {

    private static final double MIN_CATEGORY_ACCURACY = 0.70;
    private static final double MIN_PARTIAL_MATCH = 0.60;

    @Test
    void keywordClassifierMeetsBaselineOnFixtures() throws Exception {
        List<Fixture> fixtures = loadFixtures();
        assertThat(fixtures).hasSizeGreaterThanOrEqualTo(50);

        KeywordSupportClassifier classifier = new KeywordSupportClassifier();
        int categoryHits = 0;
        int priorityHits = 0;
        int partialHits = 0;

        for (Fixture fixture : fixtures) {
            var prediction = classifier.predict(fixture.subject(), fixture.message());
            boolean categoryOk = prediction.category() == fixture.expectedCategory();
            boolean priorityOk = prediction.priority() == fixture.expectedPriority();
            if (categoryOk) {
                categoryHits++;
            }
            if (priorityOk) {
                priorityHits++;
            }
            if (categoryOk || priorityOk) {
                partialHits++;
            }
        }

        double categoryAccuracy = categoryHits / (double) fixtures.size();
        double priorityAccuracy = priorityHits / (double) fixtures.size();
        double partialMatch = partialHits / (double) fixtures.size();

        assertThat(categoryAccuracy)
                .as("category accuracy=%.2f priority=%.2f partial=%.2f",
                        categoryAccuracy, priorityAccuracy, partialMatch)
                .isGreaterThanOrEqualTo(MIN_CATEGORY_ACCURACY);
        assertThat(partialMatch).isGreaterThanOrEqualTo(MIN_PARTIAL_MATCH);
    }

    private static List<Fixture> loadFixtures() throws Exception {
        try (InputStream in = SupportClassificationEvaluationTest.class
                .getResourceAsStream("/support/evaluation-fixtures.json")) {
            assertThat(in).isNotNull();
            return new JsonMapper().readValue(in, new TypeReference<>() {
            });
        }
    }

    record Fixture(
            String id,
            String subject,
            String message,
            SupportCategory expectedCategory,
            SupportPriority expectedPriority
    ) {
    }
}
