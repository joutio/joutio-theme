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
}
