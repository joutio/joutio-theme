package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jmolecules.ddd.types.ValueObject;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

/**
 * Les questions jouables d'un sujet : approuvées dans sa langue la mieux fournie. Un total toutes langues publierait
 * un sujet injouable.
 */
public record PlayableQuestions(int count) implements ValueObject {

    /** Le minimum pour publier un sujet, et pour qu'il reste publié. */
    public static final int MINIMUM = 7;

    /**
     * Les questions jouables parmi ces contenus de questions approuvées : le nombre de la langue la mieux couverte, une
     * partie se jouant dans une seule langue.
     */
    public static PlayableQuestions among(Collection<QuestionContents> approved) {
        Map<Language, Integer> perLanguage = new EnumMap<>(Language.class);
        for (QuestionContents contents : approved) {
            for (Language language : contents.languages()) {
                perLanguage.merge(language, 1, Integer::sum);
            }
        }
        int best = 0;
        for (int count : perLanguage.values()) {
            best = Math.max(best, count);
        }
        return new PlayableQuestions(best);
    }

    public boolean enough() {
        return count >= MINIMUM;
    }
}
