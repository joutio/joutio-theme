package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.exception.TopicProblems;
import org.jmolecules.ddd.types.ValueObject;

import java.util.EnumMap;
import java.util.Map;

/** Les noms d'un sujet, un par langue ; le français est obligatoire. */
public record TopicNames(Map<Language, TopicName> values) implements ValueObject {

    public TopicNames {
        if (values == null || !values.containsKey(Language.FR)) {
            throw new TopicProblems.TopicNameEmptyProblem();
        }
        values = Map.copyOf(values);
    }

    public TopicName in(Language language) {
        return values.get(language);
    }

    public TopicName french() {
        return values.get(Language.FR);
    }

    public TopicNames with(Language language, TopicName name) {
        Map<Language, TopicName> next = new EnumMap<>(values);
        next.put(language, name);
        return new TopicNames(next);
    }
}
