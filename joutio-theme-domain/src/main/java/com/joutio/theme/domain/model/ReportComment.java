package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.QuestionReportProblems;
import org.jmolecules.ddd.types.ValueObject;

/** Le commentaire libre d'un signalement : sans espaces autour, jamais vide. */
public record ReportComment(String value) implements ValueObject {

    public static final int MAX_LENGTH = 500;

    public ReportComment {
        if (value == null || value.isBlank()) {
            throw new QuestionReportProblems.InvalidQuestionReportProblem("A report comment cannot be empty");
        }
        value = value.trim();
        if (value.length() > MAX_LENGTH) {
            throw new QuestionReportProblems.InvalidQuestionReportProblem("A report comment must not exceed "
                    + MAX_LENGTH + " characters");
        }
    }
}
