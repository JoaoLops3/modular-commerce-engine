package org.example.projeto.support.domain;

public class SupportMessageNotFoundException extends RuntimeException {

    public SupportMessageNotFoundException(Long id) {
        super("Mensagem de suporte não encontrada: " + id);
    }
}
