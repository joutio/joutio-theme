package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jmolecules.ddd.types.ValueObject;

import java.util.EnumMap;
import java.util.Map;

/** Les titres personnalisés d'un sujet, par langue puis par palier ; une langue sans titre n'y figure pas. */
public record TopicTitles(Map<Language, TopicTierTitles> values) implements ValueObject {

    public static final TopicTitles NONE = new TopicTitles(Map.of());

    public TopicTitles {
        Map<Language, TopicTierTitles> kept = new EnumMap<>(Language.class);
        for (Map.Entry<Language, TopicTierTitles> entry : values.entrySet()) {
            if (!entry.getValue().none()) {
                kept.put(entry.getKey(), entry.getValue());
            }
        }
        values = Map.copyOf(kept);
    }

    public TopicTierTitles in(Language language) {
        return values.getOrDefault(language, TopicTierTitles.NONE);
    }

    /** Des titres vides retirent la langue. */
    public TopicTitles with(Language language, TopicTierTitles titles) {
        Map<Language, TopicTierTitles> next = new EnumMap<>(Language.class);
        next.putAll(values);
        next.put(language, titles);
        return new TopicTitles(next);
    }
}
