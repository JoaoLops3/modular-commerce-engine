package org.example.projeto.support.domain;

import java.util.Locale;
import java.util.Optional;

public enum SupportCategory {
    BILLING,
    TECHNICAL,
    SHIPPING,
    ACCOUNT,
    OTHER;

    public static Optional<SupportCategory> parseStrict(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(SupportCategory.valueOf(raw.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
