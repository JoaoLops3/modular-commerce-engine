package org.example.projeto.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.example.projeto.TestcontainersConfiguration;
import org.example.projeto.shared.web.ApiError;
import org.example.projeto.support.api.SupportMessageResponse;
import org.example.projeto.support.domain.SupportCategory;
import org.example.projeto.support.domain.SupportMessageStatus;
import org.example.projeto.support.domain.SupportPriority;
import org.example.projeto.support.application.AiClassificationClient;
import org.example.projeto.support.infrastructure.StubAiClassificationClient;
import org.example.projeto.support.infrastructure.SupportMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SupportApiTest {

    @LocalServerPort
    private int port;

    @Autowired
    private SupportMessageRepository supportMessageRepository;

    @Autowired
    private AiClassificationClient aiClassificationClient;

    private StubAiClassificationClient aiClient;
    private RestClient client;

    @BeforeEach
    void setUp() {
        supportMessageRepository.deleteAll();
        aiClient = (StubAiClassificationClient) aiClassificationClient;
        aiClient.resetToUnavailable();
        client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void createWithValidAiResponseClassifiesMessage() {
        aiClient.respondWith("""
                {
                  "category": "BILLING",
                  "priority": "HIGH",
                  "suggestedReply": "Vamos analisar a cobrança e retornar em breve."
                }
                """);

        ResponseEntity<SupportMessageResponse> response = client.post()
                .uri("/api/support/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "customerId", "cust-1",
                        "email", "cliente@example.com",
                        "subject", "Cobrança duplicada",
                        "message", "Fui cobrado duas vezes este mês."
                ))
                .retrieve()
                .toEntity(SupportMessageResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        SupportMessageResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(SupportMessageStatus.CLASSIFIED);
        assertThat(body.category()).isEqualTo(SupportCategory.BILLING);
        assertThat(body.priority()).isEqualTo(SupportPriority.HIGH);
        assertThat(body.suggestedReply()).contains("cobrança");
        assertThat(supportMessageRepository.count()).isEqualTo(1);
    }

    @Test
    void createWhenAiUnavailableKeepsPendingClassification() {
        aiClient.unavailable("timeout simulado");

        ResponseEntity<SupportMessageResponse> response = client.post()
                .uri("/api/support/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "subject", "App fora do ar",
                        "message", "Não consigo acessar o sistema."
                ))
                .retrieve()
                .toEntity(SupportMessageResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(SupportMessageStatus.PENDING_CLASSIFICATION);
        assertThat(response.getBody().category()).isNull();
        assertThat(supportMessageRepository.count()).isEqualTo(1);
    }

    @Test
    void createWithInvalidAiJsonNeedsReview() {
        aiClient.respondWith("""
                {"category":"INVENTED_CATEGORY","priority":"HIGH","suggestedReply":"ok"}
                """);

        ResponseEntity<SupportMessageResponse> response = client.post()
                .uri("/api/support/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "subject", "Problema estranho",
                        "message", "Algo não tipado veio da IA."
                ))
                .retrieve()
                .toEntity(SupportMessageResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(SupportMessageStatus.NEEDS_REVIEW);
        assertThat(response.getBody().category()).isNull();
    }

    @Test
    void createWithMalformedAiJsonNeedsReview() {
        aiClient.respondWith("not-json");

        SupportMessageResponse body = client.post()
                .uri("/api/support/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("subject", "X", "message", "Y"))
                .retrieve()
                .body(SupportMessageResponse.class);

        assertThat(body.status()).isEqualTo(SupportMessageStatus.NEEDS_REVIEW);
    }

    @Test
    void listFiltersByStatusAndPriority() {
        aiClient.respondWith("""
                {"category":"TECHNICAL","priority":"URGENT","suggestedReply":"Estamos investigando."}
                """);
        postMessage("Erro crítico", "Erro 500 no login");

        aiClient.unavailable("down");
        postMessage("Sem IA", "Mensagem pendente");

        List<SupportMessageResponse> pending = client.get()
                .uri("/api/support/messages?status=PENDING_CLASSIFICATION")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        assertThat(pending).hasSize(1);
        assertThat(pending.getFirst().status()).isEqualTo(SupportMessageStatus.PENDING_CLASSIFICATION);

        List<SupportMessageResponse> urgent = client.get()
                .uri("/api/support/messages?priority=URGENT")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        assertThat(urgent).hasSize(1);
        assertThat(urgent.getFirst().priority()).isEqualTo(SupportPriority.URGENT);
    }

    @Test
    void reclassifyPendingMessage() {
        aiClient.unavailable("down");
        SupportMessageResponse created = postMessage("Reclassificar", "Texto pendente");
        assertThat(created.status()).isEqualTo(SupportMessageStatus.PENDING_CLASSIFICATION);

        aiClient.respondWith("""
                {"category":"ACCOUNT","priority":"MEDIUM","suggestedReply":"Enviamos o reset."}
                """);

        ResponseEntity<SupportMessageResponse> reclassified = client.post()
                .uri("/api/support/messages/{id}/reclassify", created.id())
                .retrieve()
                .toEntity(SupportMessageResponse.class);

        assertThat(reclassified.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reclassified.getBody()).isNotNull();
        assertThat(reclassified.getBody().status()).isEqualTo(SupportMessageStatus.CLASSIFIED);
        assertThat(reclassified.getBody().category()).isEqualTo(SupportCategory.ACCOUNT);
    }

    @Test
    void reclassifyAlreadyClassifiedReturns409() {
        aiClient.respondWith("""
                {"category":"OTHER","priority":"LOW","suggestedReply":"Obrigado pelo contato."}
                """);
        SupportMessageResponse created = postMessage("Já classificada", "Elogio");

        ResponseEntity<ApiError> response = client.post()
                .uri("/api/support/messages/{id}/reclassify", created.id())
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .body(res.bodyTo(ApiError.class)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void reclassifyUnknownIdReturns404() {
        ResponseEntity<ApiError> response = client.post()
                .uri("/api/support/messages/{id}/reclassify", 999999L)
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .body(res.bodyTo(ApiError.class)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void invalidPayloadReturns400() {
        ResponseEntity<ApiError> response = client.post()
                .uri("/api/support/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("subject", "", "message", ""))
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .body(res.bodyTo(ApiError.class)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(supportMessageRepository.count()).isZero();
    }

    private SupportMessageResponse postMessage(String subject, String message) {
        ResponseEntity<SupportMessageResponse> response = client.post()
                .uri("/api/support/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("subject", subject, "message", message))
                .retrieve()
                .toEntity(SupportMessageResponse.class);
        assertThat(response.getBody()).isNotNull();
        return response.getBody();
    }
}
