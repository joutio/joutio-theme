package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.exception.QuestionReportProblems;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReportedGameTest {

    private static final PlayerIdentifier REPORTER = new PlayerIdentifier("u1");
    private static final GameIdentifier GAME = new GameIdentifier("g1");
    private static final ReportedQuestion QUESTION = new ReportedQuestion(
            new QuestionIdentifier("q1"), new TopicIdentifier("t1"), new PlayerIdentifier("creator"));

    @Test
    void aFinishedGame_playedByTheReporter_givesTheQuestionAsPlayed() {
        QuestionReportSnapshot played = snapshot();
        ReportedGame game = new ReportedGame(GAME, true, Set.of(REPORTER), played);

        assertEquals(played, game.requirePlayedBy(REPORTER, QUESTION));
    }

    @Test
    void anUnfinishedGame_isRefused() {
        ReportedGame game = new ReportedGame(GAME, false, Set.of(REPORTER), snapshot());

        assertThrows(QuestionReportProblems.QuestionReportNotAllowedProblem.class, () -> game.requirePlayedBy(REPORTER, QUESTION));
    }

    @Test
    void aReporterWhoDidNotPlay_isRefused() {
        ReportedGame game = new ReportedGame(GAME, true, Set.of(new PlayerIdentifier("u2")), snapshot());

        assertThrows(QuestionReportProblems.QuestionReportNotAllowedProblem.class, () -> game.requirePlayedBy(REPORTER, QUESTION));
    }

    @Test
    void aQuestionNotPlayedInTheGame_isRefused() {
        ReportedGame game = new ReportedGame(GAME, true, Set.of(REPORTER), null);

        assertThrows(QuestionReportProblems.QuestionReportNotAllowedProblem.class, () -> game.requirePlayedBy(REPORTER, QUESTION));
    }

    private static QuestionReportSnapshot snapshot() {
        Map<QuestionChoice, String> answers = new EnumMap<>(QuestionChoice.class);
        for (QuestionChoice choice : QuestionChoice.values()) {
            answers.put(choice, choice.name());
        }
        QuestionContent content = new QuestionContent(Language.FR, new QuestionText("Q ?"), new QuestionAnswers(answers),
                null);
        return new QuestionReportSnapshot(new QuestionContents(Map.of(Language.FR, content)), QuestionChoice.A, null);
    }
}
