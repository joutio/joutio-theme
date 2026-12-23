package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestionReportSnapshotTest {

    private static final QuestionContents FRENCH = contents(content(Language.FR, "Capitale ?", "Paris"));
    private static final QuestionReportSnapshot REPORTED = new QuestionReportSnapshot(FRENCH, QuestionChoice.A, null);

    @Test
    void theSameQuestion_doesNotDiffer() {
        assertFalse(REPORTED.differsFrom(FRENCH, QuestionChoice.A, null, Language.FR));
    }

    @Test
    void anotherCorrectAnswerOrImage_differs() {
        assertTrue(REPORTED.differsFrom(FRENCH, QuestionChoice.B, null, Language.FR));
        assertTrue(REPORTED.differsFrom(FRENCH, QuestionChoice.A, new MediaUrl("https://img/1.png"), Language.FR));
    }

    @Test
    void aRewordedAnswer_inTheReportedLanguage_differs() {
        QuestionContents reworded = contents(content(Language.FR, "Capitale ?", "Lyon"));
        assertTrue(REPORTED.differsFrom(reworded, QuestionChoice.A, null, Language.FR));
    }

    @Test
    void aReportInAMissingLanguage_isComparedInFrench() {
        QuestionContents withEnglish = FRENCH.with(content(Language.EN, "Capital?", "Paris"));
        assertFalse(REPORTED.differsFrom(withEnglish, QuestionChoice.A, null, Language.EN));
    }

    private static QuestionContents contents(QuestionContent content) {
        return QuestionContents.of(List.of(content));
    }

    private static QuestionContent content(Language language, String text, String answer) {
        return new QuestionContent(language, new QuestionText(text), new QuestionAnswers(Map.of(
                QuestionChoice.A, answer,
                QuestionChoice.B, "b",
                QuestionChoice.C, "c",
                QuestionChoice.D, "d")), null);
    }
}
