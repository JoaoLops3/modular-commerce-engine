package org.example.projeto.support.infrastructure;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import org.example.projeto.support.application.AiClassificationClient;
import org.example.projeto.support.application.AiServiceException;

/**
 * Adapter local sem rede — comportamento configurável para testes e runtime sem AI_*.
 */
public class StubAiClassificationClient implements AiClassificationClient {

    private final AtomicReference<BiFunction<String, String, String>> behavior =
            new AtomicReference<>((subject, message) -> {
                throw new AiServiceException("Cliente de IA não configurado (AI_BASE_URL / AI_API_KEY)");
            });

    @Override
    public String classifyRaw(String subject, String message) {
        return Objects.requireNonNull(behavior.get()).apply(subject, message);
    }

    public void respondWith(String rawJson) {
        behavior.set((subject, message) -> rawJson);
    }

    public void unavailable(String reason) {
        behavior.set((subject, message) -> {
            throw new AiServiceException(reason);
        });
    }

    public void resetToUnavailable() {
        unavailable("Cliente de IA não configurado (AI_BASE_URL / AI_API_KEY)");
    }
}
