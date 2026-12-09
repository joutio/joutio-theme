package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.QuestionReportProblems;
import org.jmolecules.ddd.types.ValueObject;

import java.util.Set;

/** Les motifs d'un signalement, au moins un. */
public record QuestionReportReasons(Set<QuestionReportReason> values) implements ValueObject {

    public QuestionReportReasons {
        if (values == null || values.isEmpty()) {
            throw new QuestionReportProblems.InvalidQuestionReportProblem("At least one report reason is required");
        }
        values = Set.copyOf(values);
    }
}
