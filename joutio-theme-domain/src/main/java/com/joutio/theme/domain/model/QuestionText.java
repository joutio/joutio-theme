package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.QuestionProblems;
import org.jmolecules.ddd.types.ValueObject;

/** L'énoncé d'une question dans une langue : sans espaces autour, jamais vide. */
public record QuestionText(String value) implements ValueObject {

    public static final int MAX_LENGTH = 255;

    public QuestionText {
        if (value == null || value.isBlank()) {
            throw new QuestionProblems.QuestionTextEmptyProblem();
        }
        value = value.trim();
        if (value.length() > MAX_LENGTH) {
            throw new QuestionProblems.QuestionTextTooLongProblem(MAX_LENGTH);
        }
    }
}
