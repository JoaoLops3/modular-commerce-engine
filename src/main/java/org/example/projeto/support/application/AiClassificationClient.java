package org.example.projeto.support.application;

/**
 * Porta para classificação por IA. Implementação injetável/mockável (sem rede no CI).
 */
public interface AiClassificationClient {

    /**
     * Retorna o corpo bruto da IA (JSON esperado).
     *
     * @throws AiServiceException quando o serviço falha, timeout ou está indisponível
     */
    String classifyRaw(String subject, String message);
}
