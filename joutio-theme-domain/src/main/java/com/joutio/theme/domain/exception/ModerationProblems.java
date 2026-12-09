package com.joutio.theme.domain.exception;

import com.joutio.microservice.core.domain.exception.BaseProblem;
import com.joutio.microservice.core.domain.exception.ProblemCategory;

import java.util.Map;

/** Les problèmes d'un mot de la modération. */
public final class ModerationProblems {

    private ModerationProblems() {
    }

    public static class ModerationNoteEmptyProblem extends BaseProblem {
        public ModerationNoteEmptyProblem() {
            super(
                    "urn:joutio:moderation:noteEmpty",
                    ProblemCategory.VALIDATION,
                    "Moderation note cannot be empty",
                    "An empty moderation note is left out, not kept",
                    Map.of());
        }
    }

    public static class ModerationNoteTooLongProblem extends BaseProblem {
        public ModerationNoteTooLongProblem(int maxLength) {
            super(
                    "urn:joutio:moderation:noteTooLong",
                    ProblemCategory.VALIDATION,
                    "Moderation note too long",
                    "A moderation note must not exceed " + maxLength + " characters",
                    Map.of());
        }
    }
}
