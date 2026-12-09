package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.TopicProblems;
import org.jmolecules.ddd.types.ValueObject;

/** Le titre d'un palier (ex. Histoire, palier OR → « Maréchal d'Empire ») : sans espaces autour, jamais vide. */
public record TopicTitle(String value) implements ValueObject {

    public static final int MAX_LENGTH = 40;

    public TopicTitle {
        if (value == null || value.isBlank()) {
            throw new TopicProblems.InvalidTopicTitlesProblem("a title label is required");
        }
        value = value.trim();
        if (value.length() > MAX_LENGTH) {
            throw new TopicProblems.InvalidTopicTitlesProblem("a title label must not exceed " + MAX_LENGTH
                    + " characters");
        }
    }
}
