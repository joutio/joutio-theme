package com.joutio.theme.domain.exception;

import com.joutio.microservice.core.domain.exception.BaseProblem;
import com.joutio.microservice.core.domain.exception.ProblemCategory;

import java.util.Map;

/** Les problèmes d'une question : ceux de son état portent son identifiant, ceux d'une valeur invalide non. */
public final class QuestionProblems {

    private QuestionProblems() {
    }

    public static class QuestionNotFoundProblem extends QuestionProblem {
        public QuestionNotFoundProblem(String questionId) {
            super(questionId, "urn:joutio:question:notFound",
                    ProblemCategory.BUSINESS_RESOURCE_MISSING,
                    "Question not found",
                    "The question " + questionId + " was not found", null);
        }
    }

    public static class QuestionAlreadyApprovedProblem extends QuestionProblem {
        public QuestionAlreadyApprovedProblem(String questionId) {
            super(questionId, "urn:joutio:question:alreadyApproved",
                    "Question already approved",
                    "The question " + questionId + " has already been approved");
        }
    }

    public static class QuestionAlreadyRejectedProblem extends QuestionProblem {
        public QuestionAlreadyRejectedProblem(String questionId) {
            super(questionId, "urn:joutio:question:alreadyRejected",
                    "Question already rejected",
                    "The question " + questionId + " has already been rejected");
        }
    }

    public static class NotEnoughApprovedQuestionsProblem extends TopicProblem {
        public NotEnoughApprovedQuestionsProblem(String topicId, int current, int required) {
            super(topicId, "urn:joutio:question:notEnough",
                    "Not enough approved questions",
                    "Topic requires at least " + required + " approved questions in a same language to be published,"
                            + " but its best language has only " + current,
                    Map.of("current", current, "required", required));
        }
    }

    public static class QuestionContentsEmptyProblem extends BaseProblem {
        public QuestionContentsEmptyProblem() {
            super("urn:joutio:question:contentsEmpty",
                    ProblemCategory.VALIDATION,
                    "Question contents are required",
                    "A question must have at least one localized content",
                    Map.of());
        }
    }

    public static class QuestionTextEmptyProblem extends BaseProblem {
        public QuestionTextEmptyProblem() {
            super("urn:joutio:question:textEmpty",
                    ProblemCategory.VALIDATION,
                    "Question text cannot be empty",
                    "The question text must not be empty",
                    Map.of());
        }
    }

    public static class QuestionTextTooLongProblem extends BaseProblem {
        public QuestionTextTooLongProblem(int maxLength) {
            super("urn:joutio:question:textTooLong",
                    ProblemCategory.VALIDATION,
                    "Question text too long",
                    "The question text must not exceed " + maxLength + " characters",
                    Map.of());
        }
    }

    public static class QuestionAnswersInvalidProblem extends BaseProblem {
        public QuestionAnswersInvalidProblem() {
            super("urn:joutio:question:answersInvalid",
                    ProblemCategory.VALIDATION,
                    "Invalid answers",
                    "A question must have exactly 4 non-empty answers (A, B, C, D)",
                    Map.of());
        }
    }

    public static class QuestionImageAltEmptyProblem extends BaseProblem {
        public QuestionImageAltEmptyProblem() {
            super("urn:joutio:question:imageAltEmpty",
                    ProblemCategory.VALIDATION,
                    "Question image description cannot be empty",
                    "An empty image description is removed, not kept",
                    Map.of());
        }
    }

    public static class QuestionImageAltTooLongProblem extends BaseProblem {
        public QuestionImageAltTooLongProblem(int maxLength) {
            super("urn:joutio:question:imageAltTooLong",
                    ProblemCategory.VALIDATION,
                    "Question image description too long",
                    "The question image description must not exceed " + maxLength + " characters",
                    Map.of());
        }
    }

    /**
     * Le sujet a atteint le plafond de questions du plan de son créateur ({@code limit}) ; {@code premiumLimit} : celui
     * de Premium.
     */
    public static class QuestionQuotaExceededProblem extends TopicProblem {
        public QuestionQuotaExceededProblem(String topicId, int limit, int premiumLimit) {
            super(topicId, "urn:joutio:question:quotaExceeded",
                    ProblemCategory.BUSINESS_QUOTA_EXCEEDED,
                    "Question quota exceeded",
                    "The topic has reached the maximum number of questions",
                    Map.of("limit", limit, "premiumLimit", premiumLimit));
        }
    }
}
