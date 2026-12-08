package org.example.projeto.subscriptions.api;

import org.example.projeto.subscriptions.application.ProcessWebhookService;
import org.example.projeto.subscriptions.application.ProcessWebhookService.WebhookProcessResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/webhooks/stripe")
public class StripeWebhookController {

    public static final String SIGNATURE_HEADER = "X-Webhook-Signature";

    private final ProcessWebhookService processWebhookService;

    public StripeWebhookController(ProcessWebhookService processWebhookService) {
        this.processWebhookService = processWebhookService;
    }

    /**
     * Recebe o webhook, valida HMAC e responde 2xx após registrar/processar
     * (incluindo duplicatas — idempotente).
     */
    @PostMapping
    public ResponseEntity<WebhookAckResponse> receive(
            @RequestBody String rawPayload,
            @RequestHeader(value = SIGNATURE_HEADER, required = false) String signature
    ) {
        WebhookProcessResult result = processWebhookService.process(rawPayload, signature);
        return ResponseEntity.ok(new WebhookAckResponse(
                result.eventId(),
                result.outcome().name()
        ));
    }

    public record WebhookAckResponse(String eventId, String outcome) {
    }
}
