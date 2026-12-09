package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.MediaProblems;
import org.jmolecules.ddd.types.ValueObject;

/** L'adresse d'une image (vignette, bannière, pictogramme, illustration d'une question) : jamais vide. */
public record MediaUrl(String value) implements ValueObject {

    public static final int MAX_LENGTH = 1024;

    public MediaUrl {
        if (value == null || value.isBlank()) {
            throw new MediaProblems.MediaUrlEmptyProblem();
        }
        if (value.length() > MAX_LENGTH) {
            throw new MediaProblems.MediaUrlTooLongProblem(MAX_LENGTH);
        }
    }
}
