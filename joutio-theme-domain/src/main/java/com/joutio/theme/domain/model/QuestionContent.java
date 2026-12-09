package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Contenu d'une question dans une langue : texte, réponses A-D et description de l'image ({@code imageAlt}, lue par
 * les lecteurs d'écran ; {@code null} sans image ou non renseignée). La bonne réponse et l'image sont partagées entre
 * les langues.
 */
public record QuestionContent(
        Language language,
        String text,
        Map<QuestionChoice, String> answers,
        @Nullable String imageAlt) implements ValueObject {

    public QuestionContent {
        answers = answers == null ? Map.of() : Map.copyOf(answers);
        if (imageAlt != null && imageAlt.isBlank()) {
            imageAlt = null;
        }
    }
}
