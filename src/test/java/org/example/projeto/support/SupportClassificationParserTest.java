package org.example.projeto.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.example.projeto.support.application.SupportClassificationParser;
import org.example.projeto.support.domain.SupportCategory;
import org.example.projeto.support.domain.SupportPriority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class SupportClassificationParserTest {

    private SupportClassificationParser parser;

    @BeforeEach
    void setUp() {
        parser = new SupportClassificationParser(JsonMapper.builder().build());
    }

    @Test
    void parsesValidPayload() {
        var parsed = parser.parse("""
                {"category":"shipping","priority":"medium","suggestedReply":"Segue o rastreio."}
                """);
        assertThat(parsed).isPresent();
        assertThat(parsed.get().category()).isEqualTo(SupportCategory.SHIPPING);
        assertThat(parsed.get().priority()).isEqualTo(SupportPriority.MEDIUM);
    }

    @Test
    void rejectsUnknownEnumAndMissingFields() {
        assertThat(parser.parse("""
                {"category":"NOT_REAL","priority":"HIGH","suggestedReply":"x"}
                """)).isEmpty();
        assertThat(parser.parse("""
                {"category":"BILLING","priority":"HIGH"}
                """)).isEmpty();
        assertThat(parser.parse("{")).isEmpty();
        assertThat(parser.parse("")).isEmpty();
    }
}
