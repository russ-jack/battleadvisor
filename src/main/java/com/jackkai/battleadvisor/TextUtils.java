package com.jackkai.battleadvisor;

import java.text.Normalizer;
import java.util.Locale;

/** Shared text helpers for the mod. */
public final class TextUtils {
    private TextUtils() {
    }

    /**
     * Normalizes a localized name into a comparison key. Accents, spaces,
     * punctuation and case are ignored so "Pañuelo Elegido", "panuelo elegido"
     * and "choice scarf" can all be matched consistently.
     */
    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "")
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]", "");
    }

    public static boolean nullOrBlank(String value) {
        return value == null || value.isBlank();
    }

    public static String defaultIfBlank(String value, String fallback) {
        return nullOrBlank(value) ? fallback : value;
    }
}
