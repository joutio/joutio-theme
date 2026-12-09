package com.joutio.theme.domain.model;

import com.joutio.theme.domain.exception.QuestionReportProblems;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;

/** Un signalement porte au moins une raison et un commentaire borné. */
class QuestionReportValuesTest {

    @Test
    void reasons_areNeverEmpty() {
        assertThrows(QuestionReportProblems.InvalidQuestionReportProblem.class,
                () -> new QuestionReportReasons(Set.of()));
    }

    @Test
    void comment_isBounded() {
        String tooLong = "x".repeat(ReportComment.MAX_LENGTH + 1);

        assertThrows(QuestionReportProblems.InvalidQuestionReportProblem.class, () -> new ReportComment(tooLong));
    }
}
