package com.joutio.theme.domain.exception;

import com.joutio.microservice.core.domain.exception.BaseProblem;
import com.joutio.microservice.core.domain.exception.ProblemCategory;

import java.util.Map;

/** Les problèmes des signalements de questions. */
public final class QuestionReportProblems {

    private QuestionReportProblems() {
    }

    public static class QuestionReportNotFoundProblem extends BaseProblem {
        public QuestionReportNotFoundProblem(String reportId) {
            super("urn:joutio:question:reportNotFound",
                    ProblemCategory.BUSINESS_RESOURCE_MISSING,
                    "Question report not found",
                    "No question report with id " + reportId,
                    Map.of("reportId", reportId));
        }
    }

    /** Signalement invalide : sans motif, ou commentaire vide ou trop long. */
    public static class InvalidQuestionReportProblem extends BaseProblem {
        public InvalidQuestionReportProblem(String detail) {
            super("urn:joutio:question:reportInvalid",
                    ProblemCategory.VALIDATION,
                    "Invalid question report",
                    detail,
                    Map.of());
        }
    }

    /** Signalement refusé : partie non terminée, signalant absent de la partie, ou question non jouée dans la partie. */
    public static class QuestionReportNotAllowedProblem extends BaseProblem {
        public QuestionReportNotAllowedProblem(String questionId, String gameId, String detail) {
            super("urn:joutio:question:reportNotAllowed",
                    ProblemCategory.PERMISSION,
                    "Question report not allowed",
                    detail,
                    Map.of("questionId", questionId, "gameId", gameId));
        }
    }
}
