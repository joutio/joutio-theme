package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.QuestionProblems;
import org.jmolecules.ddd.types.ValueObject;

/** La description de l'image d'une question dans une langue, lue par les lecteurs d'écran : jamais vide. */
public record ImageAlt(String value) implements ValueObject {

    public static final int MAX_LENGTH = 125;

    public ImageAlt {
        if (value == null || value.isBlank()) {
            throw new QuestionProblems.QuestionImageAltEmptyProblem();
        }
        value = value.trim();
        if (value.length() > MAX_LENGTH) {
            throw new QuestionProblems.QuestionImageAltTooLongProblem(MAX_LENGTH);
        }
    }
}
