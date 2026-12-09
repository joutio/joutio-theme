package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.TopicProblems;
import org.jmolecules.ddd.types.ValueObject;

/** La description d'un sujet dans une langue : sans espaces autour, jamais vide (une description vide s'efface). */
public record TopicDescription(String value) implements ValueObject {

    public static final int MAX_LENGTH = 500;

    public TopicDescription {
        if (value == null || value.isBlank()) {
            throw new TopicProblems.TopicDescriptionEmptyProblem();
        }
        value = value.trim();
        if (value.length() > MAX_LENGTH) {
            throw new TopicProblems.TopicDescriptionTooLongProblem(MAX_LENGTH);
        }
    }
}
