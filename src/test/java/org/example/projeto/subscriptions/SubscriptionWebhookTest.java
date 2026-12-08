package org.example.projeto.subscriptions;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.example.projeto.TestcontainersConfiguration;
import org.example.projeto.shared.web.ApiError;
import org.example.projeto.subscriptions.api.StripeWebhookController;
import org.example.projeto.subscriptions.api.StripeWebhookController.WebhookAckResponse;
import org.example.projeto.subscriptions.application.ProviderSubscription;
import org.example.projeto.subscriptions.domain.Subscription;
import org.example.projeto.subscriptions.domain.SubscriptionStatus;
import org.example.projeto.subscriptions.infrastructure.HmacWebhookSignatureVerifier;
import org.example.projeto.subscriptions.infrastructure.ProcessedEventRepository;
import org.example.projeto.subscriptions.infrastructure.StubSubscriptionProviderClient;
import org.example.projeto.subscriptions.infrastructure.SubscriptionPlanRepository;
import org.example.projeto.subscriptions.infrastructure.SubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SubscriptionWebhookTest {

    private static final String SUB_ID = "sub_test_1";
    private static final String PRICE_ID = "price_basic";

    @LocalServerPort
    private int port;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Autowired
    private SubscriptionPlanRepository subscriptionPlanRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Autowired
    private StubSubscriptionProviderClient providerClient;

    @Autowired
    private HmacWebhookSignatureVerifier signatureVerifier;

    private RestClient client;

    @BeforeEach
    void setUp() {
        processedEventRepository.deleteAll();
        subscriptionRepository.deleteAll();
        subscriptionPlanRepository.deleteAll();
        providerClient.clear();
        client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void paymentSucceededActivatesSubscription() {
        Instant periodEnd = Instant.parse("2026-04-01T00:00:00Z");
        providerClient.put(new ProviderSubscription(
                SUB_ID, PRICE_ID, "Basic", SubscriptionStatus.ACTIVE, periodEnd, 1_700_000_100L
        ));

        ResponseEntity<WebhookAckResponse> response = postSigned(
                eventJson("evt_pay_ok", "invoice.payment_succeeded", SUB_ID, true)
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().outcome()).isEqualTo("PROCESSED");

        Subscription subscription = subscriptionRepository.findByExternalSubscriptionId(SUB_ID).orElseThrow();
        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(subscription.getCurrentPeriodEnd()).isEqualTo(periodEnd);
        assertThat(subscription.getPlan().getExternalPriceId()).isEqualTo(PRICE_ID);
        assertThat(processedEventRepository.existsById("evt_pay_ok")).isTrue();
    }

    @Test
    void paymentFailedMarksPastDue() {
        providerClient.put(new ProviderSubscription(
                SUB_ID, PRICE_ID, "Basic", SubscriptionStatus.PAST_DUE,
                Instant.parse("2026-03-01T00:00:00Z"), 1_700_000_200L
        ));

        ResponseEntity<WebhookAckResponse> response = postSigned(
                eventJson("evt_pay_fail", "invoice.payment_failed", SUB_ID, true)
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Subscription subscription = subscriptionRepository.findByExternalSubscriptionId(SUB_ID).orElseThrow();
        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.PAST_DUE);
    }

    @Test
    void subscriptionDeletedMarksCanceled() {
        providerClient.put(new ProviderSubscription(
                SUB_ID, PRICE_ID, "Basic", SubscriptionStatus.ACTIVE,
                Instant.parse("2026-05-01T00:00:00Z"), 1_700_000_050L
        ));
        postSigned(eventJson("evt_seed", "invoice.payment_succeeded", SUB_ID, true));

        providerClient.remove(SUB_ID);

        ResponseEntity<WebhookAckResponse> response = postSigned(
                eventJson("evt_deleted", "customer.subscription.deleted", SUB_ID, false)
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Subscription subscription = subscriptionRepository.findByExternalSubscriptionId(SUB_ID).orElseThrow();
        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.CANCELED);
    }

    @Test
    void duplicateEventIdIsIdempotent() {
        Instant periodEnd = Instant.parse("2026-06-01T00:00:00Z");
        providerClient.put(new ProviderSubscription(
                SUB_ID, PRICE_ID, "Basic", SubscriptionStatus.ACTIVE, periodEnd, 1_700_000_300L
        ));

        String payload = eventJson("evt_dup", "invoice.payment_succeeded", SUB_ID, true);
        ResponseEntity<WebhookAckResponse> first = postSigned(payload);
        assertThat(first.getBody().outcome()).isEqualTo("PROCESSED");

        // Mudança no provedor NÃO deve ser aplicada de novo pelo mesmo event_id
        providerClient.put(new ProviderSubscription(
                SUB_ID, PRICE_ID, "Basic", SubscriptionStatus.PAST_DUE,
                Instant.parse("2026-07-01T00:00:00Z"), 1_700_000_999L
        ));

        ResponseEntity<WebhookAckResponse> second = postSigned(payload);
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(second.getBody().outcome()).isEqualTo("DUPLICATE");

        Subscription subscription = subscriptionRepository.findByExternalSubscriptionId(SUB_ID).orElseThrow();
        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(subscription.getCurrentPeriodEnd()).isEqualTo(periodEnd);
        assertThat(subscription.getProviderVersion()).isEqualTo(1_700_000_300L);
        assertThat(processedEventRepository.count()).isEqualTo(1);
    }

    @Test
    void outOfOrderEventReconcilesFromProviderCurrentState() {
        Instant recentPeriodEnd = Instant.parse("2026-08-01T00:00:00Z");
        providerClient.put(new ProviderSubscription(
                SUB_ID, PRICE_ID, "Basic", SubscriptionStatus.ACTIVE, recentPeriodEnd, 1_700_000_500L
        ));
        postSigned(eventJson("evt_recent", "invoice.payment_succeeded", SUB_ID, true));

        // Evento atrasado de falha: payload sugeriria PAST_DUE, mas o provedor ainda diz ACTIVE
        providerClient.put(new ProviderSubscription(
                SUB_ID, PRICE_ID, "Basic", SubscriptionStatus.ACTIVE, recentPeriodEnd, 1_700_000_500L
        ));

        ResponseEntity<WebhookAckResponse> delayed = postSigned(
                eventJson("evt_stale_fail", "invoice.payment_failed", SUB_ID, true)
        );

        assertThat(delayed.getStatusCode()).isEqualTo(HttpStatus.OK);
        Subscription subscription = subscriptionRepository.findByExternalSubscriptionId(SUB_ID).orElseThrow();
        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(subscription.getCurrentPeriodEnd()).isEqualTo(recentPeriodEnd);
        assertThat(subscription.getProviderVersion()).isEqualTo(1_700_000_500L);
    }

    @Test
    void invalidSignatureIsRejected() {
        String payload = eventJson("evt_bad_sig", "invoice.payment_succeeded", SUB_ID, true);

        ResponseEntity<ApiError> response = client.post()
                .uri("/api/webhooks/stripe")
                .contentType(MediaType.APPLICATION_JSON)
                .header(StripeWebhookController.SIGNATURE_HEADER, "sha256=deadbeef")
                .body(payload)
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .body(res.bodyTo(ApiError.class)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(subscriptionRepository.count()).isZero();
        assertThat(processedEventRepository.count()).isZero();
    }

    @Test
    void missingSignatureIsRejected() {
        String payload = eventJson("evt_no_sig", "invoice.payment_succeeded", SUB_ID, true);

        ResponseEntity<ApiError> response = client.post()
                .uri("/api/webhooks/stripe")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .exchange((req, res) -> ResponseEntity.status(res.getStatusCode())
                        .body(res.bodyTo(ApiError.class)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private ResponseEntity<WebhookAckResponse> postSigned(String payload) {
        return client.post()
                .uri("/api/webhooks/stripe")
                .contentType(MediaType.APPLICATION_JSON)
                .header(StripeWebhookController.SIGNATURE_HEADER, signatureVerifier.sign(payload))
                .body(payload)
                .retrieve()
                .toEntity(WebhookAckResponse.class);
    }

    private static String eventJson(String eventId, String type, String subscriptionId, boolean invoiceStyle) {
        if (invoiceStyle) {
            return """
                    {
                      "id": "%s",
                      "type": "%s",
                      "data": {
                        "object": {
                          "subscription": "%s"
                        }
                      }
                    }
                    """.formatted(eventId, type, subscriptionId);
        }
        return """
                {
                  "id": "%s",
                  "type": "%s",
                  "data": {
                    "object": {
                      "id": "%s"
                    }
                  }
                }
                """.formatted(eventId, type, subscriptionId);
    }
}
