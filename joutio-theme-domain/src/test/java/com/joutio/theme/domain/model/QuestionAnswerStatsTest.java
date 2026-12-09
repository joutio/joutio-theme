package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.QuestionIdentifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestionAnswerStatsTest {

    @Test
    void withAnswer_incrementsTotalAndCorrectOnlyWhenCorrect() {
        QuestionAnswerStats stats = QuestionAnswerStats.empty(new QuestionIdentifier("q-1"))
                .withAnswer(true)
                .withAnswer(false)
                .withAnswer(true);

        assertEquals(new QuestionIdentifier("q-1"), stats.questionId());
        assertEquals(3, stats.answerCount());
        assertEquals(2, stats.correctCount());
    }
}
