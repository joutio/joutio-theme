package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.TopicProblems;
import org.jmolecules.ddd.types.ValueObject;

/** Le nom d'un sujet dans une langue : sans espaces autour, jamais vide. */
public record TopicName(String value) implements ValueObject {

    public static final int MAX_LENGTH = 255;

    public TopicName {
        if (value == null || value.isBlank()) {
            throw new TopicProblems.TopicNameEmptyProblem();
        }
        value = value.trim();
        if (value.length() > MAX_LENGTH) {
            throw new TopicProblems.TopicNameTooLongProblem(MAX_LENGTH);
        }
    }
}
