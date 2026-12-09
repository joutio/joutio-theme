package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.ModerationProblems;
import org.jmolecules.ddd.types.ValueObject;

/**
 * Un mot de la modération (motif d'un rejet ou d'une fermeture, note d'une suspension, d'une réactivation, d'un
 * archivage, d'une clôture de signalement) : sans espaces autour, jamais vide.
 */
public record ModerationNote(String value) implements ValueObject {

    public static final int MAX_LENGTH = 500;

    public ModerationNote {
        if (value == null || value.isBlank()) {
            throw new ModerationProblems.ModerationNoteEmptyProblem();
        }
        value = value.trim();
        if (value.length() > MAX_LENGTH) {
            throw new ModerationProblems.ModerationNoteTooLongProblem(MAX_LENGTH);
        }
    }
}
