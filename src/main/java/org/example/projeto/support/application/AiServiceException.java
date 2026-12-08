package org.example.projeto.support.application;

/**
 * IA indisponível, timeout ou falha de transporte — nunca deve descartar a mensagem.
 */
public class AiServiceException extends RuntimeException {

    public AiServiceException(String message) {
        super(message);
    }

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
