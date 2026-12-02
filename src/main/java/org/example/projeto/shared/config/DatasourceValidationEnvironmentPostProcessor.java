package org.example.projeto.shared.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Profiles;

/**
 * Valida datasource no boot, exceto no profile {@code test}
 * (Testcontainers injeta a conexão via ServiceConnection).
 */
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class DatasourceValidationEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (environment.acceptsProfiles(Profiles.of("test"))) {
            return;
        }
        require(environment, "SPRING_DATASOURCE_URL", "spring.datasource.url");
        require(environment, "SPRING_DATASOURCE_USERNAME", "spring.datasource.username");
        require(environment, "SPRING_DATASOURCE_PASSWORD", "spring.datasource.password");
    }

    private static void require(ConfigurableEnvironment env, String envName, String property) {
        String value = env.getProperty(property);
        if (value == null || value.isBlank() || looksUnresolved(value)) {
            throw new IllegalStateException(
                    "Variável obrigatória ausente ou inválida: " + envName
                            + " (propriedade " + property + "). Veja .env.example.");
        }
    }

    private static boolean looksUnresolved(String value) {
        return value.contains("${SPRING_DATASOURCE_");
    }
}
