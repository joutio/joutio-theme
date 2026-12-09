package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.exception.QuestionProblems;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/** Les contenus d'une question, un par langue, au moins un. */
public record QuestionContents(Map<Language, QuestionContent> values) implements ValueObject {

    public QuestionContents {
        if (values == null || values.isEmpty()) {
            throw new QuestionProblems.QuestionContentsEmptyProblem();
        }
        values = Map.copyOf(values);
    }

    /** Les contenus donnés, chacun rangé sous sa langue. */
    public static QuestionContents of(Collection<QuestionContent> contents) {
        Map<Language, QuestionContent> values = new EnumMap<>(Language.class);
        for (QuestionContent content : contents) {
            values.put(content.language(), content);
        }
        return new QuestionContents(values);
    }

    public @Nullable QuestionContent in(Language language) {
        return values.get(language);
    }

    public Set<Language> languages() {
        return values.keySet();
    }

    /** Un contenu dans chacune des langues. */
    public boolean coverAll(Collection<Language> languages) {
        return values.keySet().containsAll(languages);
    }

    /** Le contenu remplace celui de sa langue, ou l'ajoute. */
    public QuestionContents with(QuestionContent content) {
        Map<Language, QuestionContent> next = new EnumMap<>(Language.class);
        next.putAll(values);
        next.put(content.language(), content);
        return new QuestionContents(next);
    }
}
