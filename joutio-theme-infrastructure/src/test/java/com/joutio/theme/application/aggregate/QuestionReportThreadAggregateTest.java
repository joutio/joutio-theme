package com.joutio.theme.application.aggregate;

import com.joutio.axon.test.JoutioAxonMatchers;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.application.port.out.QuestionReportFactsPort;
import com.joutio.theme.application.port.out.RequesterRightsPort;
import com.joutio.theme.application.port.out.TopicTeamPort;
import com.joutio.theme.domain.command.QuestionReportCommand;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.QuestionReportProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.QuestionAnswers;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionReportOutcome;
import com.joutio.theme.domain.model.QuestionReportReason;
import com.joutio.theme.domain.model.QuestionReportReasons;
import com.joutio.theme.domain.model.QuestionReportResult;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.QuestionText;
import com.joutio.theme.domain.model.ReportedGame;
import com.joutio.theme.domain.model.ReportedQuestion;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

class QuestionReportThreadAggregateTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final QuestionIdentifier QUESTION = new QuestionIdentifier("question-1");
    private static final QuestionReportThreadIdentifier THREAD = QuestionReportThreadIdentifier.of(QUESTION);
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");
    private static final PlayerIdentifier CREATOR = new PlayerIdentifier("creator");
    private static final PlayerIdentifier REPORTER = new PlayerIdentifier("reporter");
    private static final PlayerIdentifier WRITER = new PlayerIdentifier("writer");
    private static final QuestionReportIdentifier REPORT = new QuestionReportIdentifier("report-1");
    private static final QuestionReportSnapshot SNAPSHOT = new QuestionReportSnapshot(
            QuestionContents.of(List.of(new QuestionContent(
                    Language.FR,
                    new QuestionText("Question ?"),
                    new QuestionAnswers(Map.of(
                            QuestionChoice.A, "a",
                            QuestionChoice.B, "b",
                            QuestionChoice.C, "c",
                            QuestionChoice.D, "d")),
                    null))),
            QuestionChoice.A,
            null);
    private static final QuestionReportReasons REASONS =
            new QuestionReportReasons(Set.of(QuestionReportReason.ANSWERS));
    private static final ModerationNote FIXED = new ModerationNote("Corrigé");

    private final AggregateTestFixture<QuestionReportThreadAggregate> fixture =
            new AggregateTestFixture<>(QuestionReportThreadAggregate.class);

    QuestionReportThreadAggregateTest() {
        Map<PlayerIdentifier, TopicTeamRole> roles = Map.of(
                CREATOR, TopicTeamRole.CREATOR,
                WRITER, TopicTeamRole.WRITER);
        TopicTeamPort team = (topicId, playerId) -> roles.get(playerId);
        fixture.registerInjectableResource(team);
        fixture.registerInjectableResource((RequesterRightsPort) this::rightsOf);
        fixture.registerInjectableResource(new QuestionReportFactsPort() {
            @Override
            public @Nullable ReportedQuestion questionOf(QuestionIdentifier questionId) {
                return question;
            }

            @Override
            public @Nullable ReportedGame gameOf(GameIdentifier gameId, QuestionIdentifier questionId) {
                return game;
            }
        });
    }

    private final Map<PlayerIdentifier, PlayerPlan> plans = new HashMap<>();
    private final Set<PlayerIdentifier> staffs = new HashSet<>();
    private @Nullable ReportedQuestion question = new ReportedQuestion(QUESTION, TOPIC, CREATOR);
    private @Nullable ReportedGame game = game(true, Set.of(REPORTER, CREATOR), SNAPSHOT);

    @Test
    void report_opensAReport() {
        fixture.givenCurrentTime(NOW)
                .when(report(REASONS))
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        QuestionReportEvent.QuestionReportedEvent.class,
                        event -> {
                            QuestionReportEvent.QuestionReportedEvent reported =
                                    (QuestionReportEvent.QuestionReportedEvent) event;
                            return THREAD.equals(reported.threadId()) && REPORTER.equals(reported.reporterId());
                        }));
    }

    @Test
    void report_whileOpen_returnsTheOpenReport() {
        fixture.givenCurrentTime(NOW).andGiven(reported())
                .when(report(REASONS))
                .expectNoEvents()
                .expectResultMessagePayload(new QuestionReportResult(REPORT, false));
    }

    @Test
    void resolve_byTheCreator_resolvesTheReport() {
        fixture.givenCurrentTime(NOW).andGiven(reported())
                .when(new QuestionReportCommand.ResolveQuestionReportCommand(THREAD, REPORT,
                        CREATOR, FIXED))
                .expectEvents(new QuestionReportEvent.QuestionReportResolvedEvent(THREAD, REPORT, QUESTION, TOPIC,
                        FIXED, CREATOR, NOW));
    }



    @Test
    void closeOpenReports_dismissesEachOpenReportAndSkipsTheClosedOnes() {
        QuestionReportIdentifier second = new QuestionReportIdentifier("report-2");
        QuestionReportIdentifier closed = new QuestionReportIdentifier("report-3");
        fixture.givenCurrentTime(NOW).andGiven(
                        reported(),
                        reported(second, WRITER),
                        reported(closed, CREATOR),
                        new QuestionReportEvent.QuestionReportResolvedEvent(THREAD, closed, QUESTION, TOPIC, null,
                                CREATOR, NOW))
                .when(new QuestionReportCommand.CloseOpenQuestionReportsCommand(THREAD, CREATOR,
                        QuestionReportOutcome.DISMISSED, null))
                .expectEvents(
                        new QuestionReportEvent.QuestionReportDismissedEvent(THREAD, REPORT, QUESTION, TOPIC, null,
                                CREATOR, NOW),
                        new QuestionReportEvent.QuestionReportDismissedEvent(THREAD, second, QUESTION, TOPIC, null,
                                CREATOR, NOW));
    }

    @Test
    void closeOpenReports_resolved_resolvesThem() {
        fixture.givenCurrentTime(NOW).andGiven(reported())
                .when(new QuestionReportCommand.CloseOpenQuestionReportsCommand(THREAD, CREATOR,
                        QuestionReportOutcome.RESOLVED, FIXED))
                .expectEvents(new QuestionReportEvent.QuestionReportResolvedEvent(THREAD, REPORT, QUESTION, TOPIC,
                        FIXED, CREATOR, NOW));
    }

    @Test
    void closeOpenReports_withNothingOpen_isANoOp() {
        fixture.givenCurrentTime(NOW).andGiven(reported(), new QuestionReportEvent.QuestionReportResolvedEvent(THREAD,
                        REPORT, QUESTION, TOPIC, null, CREATOR, NOW))
                .when(new QuestionReportCommand.CloseOpenQuestionReportsCommand(THREAD, CREATOR,
                        QuestionReportOutcome.DISMISSED, null))
                .expectNoEvents();
    }

    @Test
    void closeOpenReports_byAWriter_isRejected() {
        fixture.givenCurrentTime(NOW).andGiven(reported())
                .when(new QuestionReportCommand.CloseOpenQuestionReportsCommand(THREAD, WRITER,
                        QuestionReportOutcome.DISMISSED, null))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void resolve_unknownReport_isRejected() {
        fixture.givenCurrentTime(NOW).andGiven(reported())
                .when(new QuestionReportCommand.ResolveQuestionReportCommand(THREAD,
                        new QuestionReportIdentifier("unknown"), asStaff(CREATOR), null))
                .expectException(QuestionReportProblems.QuestionReportNotFoundProblem.class);
    }

    @Test
    void report_afterTheClosure_opensANewReport() {
        fixture.givenCurrentTime(NOW).andGiven(reported(), new QuestionReportEvent.QuestionReportDismissedEvent(THREAD, REPORT, QUESTION,
                        TOPIC, null, CREATOR, NOW))
                .when(report(REASONS))
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        QuestionReportEvent.QuestionReportedEvent.class,
                        event -> !REPORT.equals(((QuestionReportEvent.QuestionReportedEvent) event).reportId())));
    }

    @Test
    void report_ofAGameStillInProgress_isRefused() {
        game = game(false, Set.of(REPORTER, CREATOR), SNAPSHOT);
        fixture.givenCurrentTime(NOW)
                .when(report(REASONS))
                .expectException(QuestionReportProblems.QuestionReportNotAllowedProblem.class);
    }

    @Test
    void report_ofAGameTheReporterDidNotPlay_isRefused() {
        game = game(true, Set.of(CREATOR, WRITER), SNAPSHOT);
        fixture.givenCurrentTime(NOW)
                .when(report(REASONS))
                .expectException(QuestionReportProblems.QuestionReportNotAllowedProblem.class);
    }

    @Test
    void report_ofAQuestionNotPlayedInTheGame_isRefused() {
        game = game(true, Set.of(REPORTER, CREATOR), null);
        fixture.givenCurrentTime(NOW)
                .when(report(REASONS))
                .expectException(QuestionReportProblems.QuestionReportNotAllowedProblem.class);
    }

    @Test
    void report_ofAGameUnknownOnTheCommandSide_isRefused() {
        game = null;
        fixture.givenCurrentTime(NOW)
                .when(report(REASONS))
                .expectException(QuestionReportProblems.QuestionReportNotAllowedProblem.class);
    }

    @Test
    void report_ofAnUnknownQuestion_isRejected() {
        question = null;
        fixture.givenCurrentTime(NOW)
                .when(report(REASONS))
                .expectException(QuestionProblems.QuestionNotFoundProblem.class);
    }

    @Test
    void report_recordsTheTopicAndItsCreatorReadOnTheCommandSide() {
        fixture.givenCurrentTime(NOW)
                .when(report(REASONS))
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        QuestionReportEvent.QuestionReportedEvent.class,
                        event -> {
                            QuestionReportEvent.QuestionReportedEvent reported =
                                    (QuestionReportEvent.QuestionReportedEvent) event;
                            return TOPIC.equals(reported.topicId()) && CREATOR.equals(reported.topicCreatorId())
                                    && SNAPSHOT.equals(reported.snapshot());
                        }));
    }

    private static QuestionReportCommand.ReportQuestionCommand report(QuestionReportReasons reasons) {
        return new QuestionReportCommand.ReportQuestionCommand(THREAD, QUESTION, REPORTER, new GameIdentifier("game-1"),
                reasons, null, Language.FR);
    }

    private static ReportedGame game(boolean finished,
                                     Set<PlayerIdentifier> players,
                                     @Nullable QuestionReportSnapshot played) {
        return new ReportedGame(new GameIdentifier("game-1"), finished, players, played);
    }

    private void premium(PlayerIdentifier playerId) {
        plans.put(playerId, PlayerPlan.PREMIUM);
    }

    private PlayerPlan planOf(PlayerIdentifier playerId) {
        return plans.getOrDefault(playerId, PlayerPlan.FREE);
    }

    private PlayerIdentifier asStaff(PlayerIdentifier playerId) {
        staffs.add(playerId);
        return playerId;
    }

    private RequesterRights rightsOf(PlayerIdentifier playerId) {
        return RequesterRights.of(playerId, planOf(playerId), staffs.contains(playerId));
    }

    private static QuestionReportEvent.QuestionReportedEvent reported() {
        return reported(REPORT, REPORTER);
    }

    private static QuestionReportEvent.QuestionReportedEvent reported(QuestionReportIdentifier reportId,
                                                                      PlayerIdentifier reporterId) {
        return new QuestionReportEvent.QuestionReportedEvent(THREAD, reportId, QUESTION, TOPIC, CREATOR, reporterId,
                new GameIdentifier("game-1"), REASONS, null, Language.FR, SNAPSHOT,
                NOW);
    }
}
