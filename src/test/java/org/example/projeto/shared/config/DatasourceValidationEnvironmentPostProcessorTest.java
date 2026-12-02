package org.example.projeto.shared.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

class DatasourceValidationEnvironmentPostProcessorTest {

    private final DatasourceValidationEnvironmentPostProcessor processor =
            new DatasourceValidationEnvironmentPostProcessor();

    @Test
    void skipsValidationWhenTestProfileIsActive() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("test");

        assertDoesNotThrow(() -> processor.postProcessEnvironment(env, new SpringApplication()));
    }

    @Test
    void failsFastWhenDatasourceUrlIsMissingOutsideTest() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("spring.datasource.username", "projeto");
        env.setProperty("spring.datasource.password", "projeto");

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> processor.postProcessEnvironment(env, new SpringApplication())
        );
        assertTrue(ex.getMessage().contains("SPRING_DATASOURCE_URL"));
    }

    @Test
    void acceptsConfiguredDatasourceOutsideTest() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/projeto");
        env.setProperty("spring.datasource.username", "projeto");
        env.setProperty("spring.datasource.password", "projeto");

        assertDoesNotThrow(() -> processor.postProcessEnvironment(env, new SpringApplication()));
    }
}
