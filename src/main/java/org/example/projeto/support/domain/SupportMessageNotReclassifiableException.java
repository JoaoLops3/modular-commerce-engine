package org.example.projeto.support.domain;

public class SupportMessageNotReclassifiableException extends RuntimeException {

    public SupportMessageNotReclassifiableException(Long id, SupportMessageStatus status) {
        super("Mensagem " + id + " não pode ser reclassificada no status " + status);
    }
}
