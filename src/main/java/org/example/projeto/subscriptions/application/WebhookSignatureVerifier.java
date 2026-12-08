package org.example.projeto.subscriptions.application;

/**
 * Valida a assinatura HMAC do webhook. Segredo vem de configuração/env.
 */
public interface WebhookSignatureVerifier {

    void verify(String payload, String signatureHeader);
}
