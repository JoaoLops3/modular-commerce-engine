package org.example.projeto.support.domain;

import java.util.Locale;
import java.util.Optional;

public enum SupportPriority {
    LOW,
    MEDIUM,
    HIGH,
    URGENT;

    public static Optional<SupportPriority> parseStrict(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(SupportPriority.valueOf(raw.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
