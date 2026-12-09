package com.joutio.theme.domain.exception;

import com.joutio.microservice.core.domain.exception.BaseProblem;
import com.joutio.microservice.core.domain.exception.ProblemCategory;

import java.util.Map;

/** Les problèmes d'une adresse d'image. */
public final class MediaProblems {

    private MediaProblems() {
    }

    public static class MediaUrlEmptyProblem extends BaseProblem {
        public MediaUrlEmptyProblem() {
            super(
                    "urn:joutio:media:urlEmpty",
                    ProblemCategory.VALIDATION,
                    "Image URL cannot be empty",
                    "An empty image URL is removed, not kept",
                    Map.of());
        }
    }

    public static class MediaUrlTooLongProblem extends BaseProblem {
        public MediaUrlTooLongProblem(int maxLength) {
            super(
                    "urn:joutio:media:urlTooLong",
                    ProblemCategory.VALIDATION,
                    "Image URL too long",
                    "An image URL must not exceed " + maxLength + " characters",
                    Map.of());
        }
    }
}
