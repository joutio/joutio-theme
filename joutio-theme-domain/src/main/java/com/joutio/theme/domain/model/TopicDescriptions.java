package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/** Les descriptions d'un sujet, une par langue ; aucune n'est obligatoire. */
public record TopicDescriptions(Map<Language, TopicDescription> values) implements ValueObject {

    public static final TopicDescriptions NONE = new TopicDescriptions(Map.of());

    public TopicDescriptions {
        values = Map.copyOf(values);
    }

    public @Nullable TopicDescription in(Language language) {
        return values.get(language);
    }

    /** {@code description} nulle : la description de la langue est effacée. */
    public TopicDescriptions with(Language language, @Nullable TopicDescription description) {
        Map<Language, TopicDescription> next = new EnumMap<>(Language.class);
        next.putAll(values);
        if (description == null) {
            next.remove(language);
        } else {
            next.put(language, description);
        }
        return new TopicDescriptions(next);
    }
}
