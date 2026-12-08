package org.example.projeto.subscriptions.infrastructure;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.example.projeto.subscriptions.application.WebhookSignatureVerifier;
import org.example.projeto.subscriptions.domain.InvalidWebhookSignatureException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * HMAC-SHA256 no corpo bruto: header {@code X-Webhook-Signature: sha256=<hex>}.
 * Segredo exclusivamente via {@code WEBHOOK_HMAC_SECRET} / propriedade configurada.
 */
@Component
public class HmacWebhookSignatureVerifier implements WebhookSignatureVerifier {

    private static final String PREFIX = "sha256=";

    private final byte[] secret;

    public HmacWebhookSignatureVerifier(
            @Value("${app.webhooks.hmac-secret}") String secret
    ) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "Variável obrigatória ausente: WEBHOOK_HMAC_SECRET (app.webhooks.hmac-secret). Veja .env.example.");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public void verify(String payload, String signatureHeader) {
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new InvalidWebhookSignatureException("Assinatura do webhook ausente");
        }
        String provided = signatureHeader.startsWith(PREFIX)
                ? signatureHeader.substring(PREFIX.length())
                : signatureHeader;
        String expected = hmacHex(payload);
        if (!MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8)
        )) {
            throw new InvalidWebhookSignatureException("Assinatura do webhook inválida");
        }
    }

    /** Gera o header de assinatura (útil em testes e ferramentas locais). */
    public String sign(String payload) {
        return PREFIX + hmacHex(payload);
    }

    private String hmacHex(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new IllegalStateException("Falha ao calcular HMAC do webhook", ex);
        }
    }
}
