package org.example.projeto.support.evaluation;

import java.util.Locale;
import org.example.projeto.support.domain.SupportCategory;
import org.example.projeto.support.domain.SupportPriority;

/**
 * Classificador heurístico local para a suite de avaliação (sem rede / sem custo).
 */
final class KeywordSupportClassifier {

    record Prediction(SupportCategory category, SupportPriority priority) {
    }

    Prediction predict(String subject, String message) {
        String text = (subject + " " + message).toLowerCase(Locale.ROOT);

        SupportCategory category;
        if (containsAny(text, "fatura", "cobran", "estorno", "cartão", "cartao", "pagamento", "nota fiscal", "plano")) {
            category = SupportCategory.BILLING;
        } else if (containsAny(text, "erro 500", "travando", "aplicativo", "dashboard", "lent", "bug", "login")) {
            category = SupportCategory.TECHNICAL;
        } else if (containsAny(text, "pedido", "rastreio", "entrega", "prazo", "endereço", "endereco", "envio")) {
            category = SupportCategory.SHIPPING;
        } else if (containsAny(text, "senha", "2fa", "conta", "e-mail da conta", "email da conta", "acesso")) {
            category = SupportCategory.ACCOUNT;
        } else {
            category = SupportCategory.OTHER;
        }

        SupportPriority priority;
        if (containsAny(text, "urgente", "sem acesso", "erro 500", "não chegou", "nao chegou")) {
            priority = SupportPriority.URGENT;
            if (category == SupportCategory.SHIPPING || category == SupportCategory.BILLING) {
                priority = SupportPriority.HIGH;
            }
        } else if (containsAny(text, "duas vezes", "fecha sozinho", "atrasado", "bloqueado")) {
            priority = SupportPriority.HIGH;
        } else if (containsAny(text, "alterar", "trocar", "elogio", "parceria", "documentação", "documentacao")) {
            priority = SupportPriority.LOW;
        } else {
            priority = SupportPriority.MEDIUM;
        }

        return new Prediction(category, priority);
    }

    private static boolean containsAny(String text, String... needles) {
        for (String needle : needles) {
            if (text.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
