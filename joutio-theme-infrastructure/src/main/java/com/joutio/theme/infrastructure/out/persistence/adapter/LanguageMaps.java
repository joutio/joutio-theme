package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.microservice.core.domain.model.i18n.Language;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Les valeurs par langue sont stockées par code de langue ({@code fr}, {@code en}). */
final class LanguageMaps {

    private LanguageMaps() {
    }

    static <V> Map<String, V> byCode(Map<Language, V> values) {
        Map<String, V> stored = new LinkedHashMap<>();
        for (Map.Entry<Language, V> entry : values.entrySet()) {
            stored.put(entry.getKey().code(), entry.getValue());
        }
        return stored;
    }

    static <V> Map<Language, V> byLanguage(Map<String, V> stored) {
        Map<Language, V> values = new EnumMap<>(Language.class);
        if (stored == null) {
            return values;
        }
        for (Map.Entry<String, V> entry : stored.entrySet()) {
            values.put(Language.fromCode(entry.getKey()), entry.getValue());
        }
        return values;
    }
}
