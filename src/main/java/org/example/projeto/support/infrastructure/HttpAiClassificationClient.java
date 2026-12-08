package org.example.projeto.support.infrastructure;

import java.util.Map;
import org.example.projeto.support.application.AiClassificationClient;
import org.example.projeto.support.application.AiServiceException;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Cliente HTTP configurável via AI_BASE_URL / AI_API_KEY / modelo.
 * Esperado: POST {baseUrl}/v1/classify → corpo JSON de classificação.
 */
public class HttpAiClassificationClient implements AiClassificationClient {

    private final RestClient restClient;
    private final String model;

    public HttpAiClassificationClient(String baseUrl, String apiKey, String model) {
        this.model = model;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
    }

    @Override
    public String classifyRaw(String subject, String message) {
        try {
            String body = restClient.post()
                    .uri("/v1/classify")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "model", model,
                            "subject", subject,
                            "message", message
                    ))
                    .retrieve()
                    .body(String.class);
            if (body == null || body.isBlank()) {
                throw new AiServiceException("Resposta vazia do serviço de IA");
            }
            return body;
        } catch (AiServiceException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new AiServiceException("Falha ao chamar serviço de IA", ex);
        } catch (RuntimeException ex) {
            throw new AiServiceException("Falha inesperada ao chamar serviço de IA", ex);
        }
    }
}
