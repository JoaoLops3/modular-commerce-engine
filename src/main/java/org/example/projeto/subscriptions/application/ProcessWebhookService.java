package org.example.projeto.subscriptions.application;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.example.projeto.subscriptions.domain.ProcessedEvent;
import org.example.projeto.subscriptions.domain.Subscription;
import org.example.projeto.subscriptions.domain.SubscriptionPlan;
import org.example.projeto.subscriptions.domain.SubscriptionStatus;
import org.example.projeto.subscriptions.infrastructure.ProcessedEventRepository;
import org.example.projeto.subscriptions.infrastructure.SubscriptionPlanRepository;
import org.example.projeto.subscriptions.infrastructure.SubscriptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ProcessWebhookService {

    private static final Logger log = LoggerFactory.getLogger(ProcessWebhookService.class);

    private static final Set<String> RECONCILE_EVENT_TYPES = Set.of(
            "invoice.payment_succeeded",
            "invoice.payment_failed",
            "customer.subscription.deleted",
            "customer.subscription.updated"
    );

    private final WebhookSignatureVerifier signatureVerifier;
    private final ProcessedEventRepository processedEventRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final SubscriptionProviderClient providerClient;
    private final JsonMapper jsonMapper;

    public ProcessWebhookService(
            WebhookSignatureVerifier signatureVerifier,
            ProcessedEventRepository processedEventRepository,
            SubscriptionRepository subscriptionRepository,
            SubscriptionPlanRepository subscriptionPlanRepository,
            SubscriptionProviderClient providerClient,
            JsonMapper jsonMapper
    ) {
        this.signatureVerifier = signatureVerifier;
        this.processedEventRepository = processedEventRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionPlanRepository = subscriptionPlanRepository;
        this.providerClient = providerClient;
        this.jsonMapper = jsonMapper;
    }

    /**
     * Valida HMAC, garante idempotência por {@code event_id} e reconcilia via provedor
     * (não confia no payload para o estado final — protege contra eventos fora de ordem).
     */
    @Transactional
    public WebhookProcessResult process(String rawPayload, String signatureHeader) {
        signatureVerifier.verify(rawPayload, signatureHeader);

        JsonNode root = parse(rawPayload);
        String eventId = textOrThrow(root, "id", "event id");
        String eventType = textOrThrow(root, "type", "event type");

        if (processedEventRepository.existsById(eventId)) {
            log.info("Webhook duplicado ignorado: eventId={}", eventId);
            return WebhookProcessResult.duplicate(eventId);
        }

        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(eventId, eventType));
        } catch (DataIntegrityViolationException ex) {
            // Corrida entre retries: UNIQUE em event_id → mesmo efeito idempotente.
            log.info("Webhook duplicado (corrida) ignorado: eventId={}", eventId);
            return WebhookProcessResult.duplicate(eventId);
        }

        if (!RECONCILE_EVENT_TYPES.contains(eventType)) {
            log.info("Evento registrado sem reconciliação: type={} eventId={}", eventType, eventId);
            return WebhookProcessResult.ignored(eventId, eventType);
        }

        String externalSubscriptionId = extractSubscriptionId(root, eventType);
        reconcile(externalSubscriptionId, eventType);
        return WebhookProcessResult.processed(eventId, eventType);
    }

    private void reconcile(String externalSubscriptionId, String eventType) {
        Optional<ProviderSubscription> snapshot =
                providerClient.fetchCurrentSubscription(externalSubscriptionId);

        if (snapshot.isEmpty()) {
            // Provedor não achou (ex.: deleted) → marca local como CANCELED se existir.
            subscriptionRepository.findByExternalSubscriptionId(externalSubscriptionId)
                    .ifPresent(existing -> existing.reconcileFromProvider(
                            existing.getPlan(),
                            SubscriptionStatus.CANCELED,
                            existing.getCurrentPeriodEnd(),
                            Math.max(existing.getProviderVersion(), Instant.now().getEpochSecond())
                    ));
            log.info(
                    "Reconciliação sem snapshot do provedor: subscriptionId={} type={}",
                    externalSubscriptionId,
                    eventType
            );
            return;
        }

        ProviderSubscription current = snapshot.get();
        SubscriptionPlan plan = subscriptionPlanRepository
                .findByExternalPriceId(current.externalPriceId())
                .orElseGet(() -> subscriptionPlanRepository.save(
                        new SubscriptionPlan(current.externalPriceId(), current.planName())
                ));

        Optional<Subscription> existing =
                subscriptionRepository.findByExternalSubscriptionId(current.externalSubscriptionId());

        if (existing.isPresent()) {
            existing.get().reconcileFromProvider(
                    plan,
                    current.status(),
                    current.currentPeriodEnd(),
                    current.version()
            );
        } else {
            subscriptionRepository.save(new Subscription(
                    current.externalSubscriptionId(),
                    plan,
                    current.status(),
                    current.currentPeriodEnd(),
                    current.version()
            ));
        }
    }

    private JsonNode parse(String rawPayload) {
        try {
            return jsonMapper.readTree(rawPayload);
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Payload do webhook inválido", ex);
        }
    }

    private static String textOrThrow(JsonNode root, String field, String label) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull() || node.asText().isBlank()) {
            throw new IllegalArgumentException("Campo obrigatório ausente: " + label);
        }
        return node.asText();
    }

    private static String extractSubscriptionId(JsonNode root, String eventType) {
        JsonNode object = root.path("data").path("object");
        if (eventType.startsWith("customer.subscription.")) {
            String id = object.path("id").asText(null);
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("subscription id ausente no evento " + eventType);
            }
            return id;
        }
        // invoice.* — subscription pode ser string ou objeto expandido
        JsonNode subscriptionNode = object.get("subscription");
        if (subscriptionNode == null || subscriptionNode.isNull()) {
            throw new IllegalArgumentException("subscription id ausente no evento " + eventType);
        }
        if (subscriptionNode.isTextual()) {
            String id = subscriptionNode.asText();
            if (id.isBlank()) {
                throw new IllegalArgumentException("subscription id ausente no evento " + eventType);
            }
            return id;
        }
        String id = subscriptionNode.path("id").asText(null);
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("subscription id ausente no evento " + eventType);
        }
        return id;
    }

    public record WebhookProcessResult(String eventId, String eventType, Outcome outcome) {

        public enum Outcome {
            PROCESSED,
            DUPLICATE,
            IGNORED
        }

        static WebhookProcessResult processed(String eventId, String eventType) {
            return new WebhookProcessResult(eventId, eventType, Outcome.PROCESSED);
        }

        static WebhookProcessResult duplicate(String eventId) {
            return new WebhookProcessResult(eventId, null, Outcome.DUPLICATE);
        }

        static WebhookProcessResult ignored(String eventId, String eventType) {
            return new WebhookProcessResult(eventId, eventType, Outcome.IGNORED);
        }
    }
}
