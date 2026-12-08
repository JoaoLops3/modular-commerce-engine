package org.example.projeto.support;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.example.projeto.support.application.AiServiceException;
import org.example.projeto.support.infrastructure.HttpAiClassificationClient;
import org.junit.jupiter.api.Test;

class HttpAiClassificationClientTest {

    @Test
    void wrapsTransportFailuresAsAiServiceException() {
        HttpAiClassificationClient client =
                new HttpAiClassificationClient("http://127.0.0.1:1", "test-key", "support-classifier-v1");

        assertThatThrownBy(() -> client.classifyRaw("assunto", "mensagem"))
                .isInstanceOf(AiServiceException.class)
                .hasMessageContaining("Falha ao chamar serviço de IA");
    }
}
