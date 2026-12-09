package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.exception.QuestionProblems;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Les contenus d'une question : un par langue, quatre réponses non vides, un énoncé borné. */
class QuestionContentsTest {

    private static final Map<QuestionChoice, String> ANSWERS = Map.of(
            QuestionChoice.A, " Paris ",
            QuestionChoice.B, "Lyon",
            QuestionChoice.C, "Lille",
            QuestionChoice.D, "Nice");

    @Test
    void answers_areTrimmed() {
        assertEquals("Paris", new QuestionAnswers(ANSWERS).text(QuestionChoice.A));
    }

    @Test
    void answers_needFourNonBlankChoices() {
        Map<QuestionChoice, String> three = Map.of(QuestionChoice.A, "a", QuestionChoice.B, "b", QuestionChoice.C, "c");
        Map<QuestionChoice, String> blank = Map.of(
                QuestionChoice.A, "a",
                QuestionChoice.B, "b",
                QuestionChoice.C, "c",
                QuestionChoice.D, " ");

        assertThrows(QuestionProblems.QuestionAnswersInvalidProblem.class, () -> new QuestionAnswers(three));
        assertThrows(QuestionProblems.QuestionAnswersInvalidProblem.class, () -> new QuestionAnswers(blank));
    }

    @Test
    void text_isBounded() {
        String tooLong = "x".repeat(QuestionText.MAX_LENGTH + 1);

        assertThrows(QuestionProblems.QuestionTextTooLongProblem.class, () -> new QuestionText(tooLong));
        assertThrows(QuestionProblems.QuestionTextEmptyProblem.class, () -> new QuestionText(" "));
    }

    @Test
    void contents_areKeptByLanguage() {
        QuestionContents contents = QuestionContents.of(List.of(content(Language.FR)));
        QuestionContents translated = contents.with(content(Language.EN));

        assertEquals(Set.of(Language.FR), contents.languages());
        assertTrue(translated.coverAll(Set.of(Language.FR, Language.EN)));
        assertFalse(contents.coverAll(Set.of(Language.EN)));
    }

    @Test
    void contents_areNeverEmpty() {
        assertThrows(QuestionProblems.QuestionContentsEmptyProblem.class, () -> QuestionContents.of(List.of()));
    }

    private static QuestionContent content(Language language) {
        return new QuestionContent(language, new QuestionText("Capitale ?"), new QuestionAnswers(ANSWERS), null);
    }
}
