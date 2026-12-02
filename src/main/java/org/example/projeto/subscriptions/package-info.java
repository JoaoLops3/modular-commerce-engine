/**
 * Domínio subscriptions: webhooks e assinaturas.
 * Idempotência por eventId UNIQUE, validação HMAC e eventos fora de ordem (ack + no-op).
 */
package org.example.projeto.subscriptions;
