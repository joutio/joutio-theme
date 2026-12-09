package com.joutio.theme.domain.aggregate;

import com.joutio.axon.test.JoutioAxonMatchers;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.command.QuestionReportCommand;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.exception.QuestionReportProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.ModerationNote;
import com.joutio.theme.domain.model.QuestionAnswers;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionReportReason;
import com.joutio.theme.domain.model.QuestionReportReasons;
import com.joutio.theme.domain.model.QuestionReportResult;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.QuestionText;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.modelling.command.Repository;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

import java.time.Instant;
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

    /** Ce que fait {@code QuestionCommandHandler} : il lit le rôle du demandeur et le donne au fil. */
    static final class TeamRoles {

        private final Repository<QuestionReportThreadAggregate> threads;
        private final Map<PlayerIdentifier, TopicTeamRole> roles;

        TeamRoles(Repository<QuestionReportThreadAggregate> threads, Map<PlayerIdentifier, TopicTeamRole> roles) {
            this.threads = threads;
            this.roles = roles;
        }

        @CommandHandler
        void handle(QuestionReportCommand.ResolveQuestionReportCommand command) {
            TopicTeamRole role = roles.get(command.requester().playerId());
            threads.load(command.threadId().value()).execute(thread -> thread.resolve(command, role));
        }

        @CommandHandler
        void handle(QuestionReportCommand.DismissQuestionReportCommand command) {
            TopicTeamRole role = roles.get(command.requester().playerId());
            threads.load(command.threadId().value()).execute(thread -> thread.dismiss(command, role));
        }
    }

    QuestionReportThreadAggregateTest() {
        Map<PlayerIdentifier, TopicTeamRole> roles = Map.of(
                CREATOR, TopicTeamRole.CREATOR,
                WRITER, TopicTeamRole.WRITER);
        fixture.registerAnnotatedCommandHandler(new TeamRoles(fixture.getRepository(), roles));
    }

    @Test
    void report_opensAReport() {
        fixture.givenNoPriorActivity()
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
        fixture.given(reported())
                .when(report(REASONS))
                .expectNoEvents()
                .expectResultMessagePayload(new QuestionReportResult(REPORT, false));
    }

    @Test
    void resolve_byTheCreator_resolvesTheReport() {
        fixture.given(reported())
                .when(new QuestionReportCommand.ResolveQuestionReportCommand(THREAD, REPORT,
                        Requester.player(CREATOR, false), FIXED, NOW))
                .expectEvents(new QuestionReportEvent.QuestionReportResolvedEvent(THREAD, REPORT, QUESTION, TOPIC,
                        FIXED, CREATOR, NOW));
    }

    @Test
    void dismiss_byAWriter_isRejected() {
        fixture.given(reported())
                .when(new QuestionReportCommand.DismissQuestionReportCommand(THREAD, REPORT,
                        Requester.player(WRITER, true), null, NOW))
                .expectException(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void dismiss_closedReport_isANoOp() {
        fixture.given(reported(), new QuestionReportEvent.QuestionReportResolvedEvent(THREAD, REPORT, QUESTION, TOPIC,
                        null, CREATOR, NOW))
                .when(new QuestionReportCommand.DismissQuestionReportCommand(THREAD, REPORT,
                        Requester.player(CREATOR, false), null, NOW))
                .expectNoEvents();
    }

    @Test
    void resolve_unknownReport_isRejected() {
        fixture.given(reported())
                .when(new QuestionReportCommand.ResolveQuestionReportCommand(THREAD,
                        new QuestionReportIdentifier("unknown"), Requester.staff(CREATOR), null, NOW))
                .expectException(QuestionReportProblems.QuestionReportNotFoundProblem.class);
    }

    @Test
    void report_afterTheClosure_opensANewReport() {
        fixture.given(reported(), new QuestionReportEvent.QuestionReportDismissedEvent(THREAD, REPORT, QUESTION,
                        TOPIC, null, CREATOR, NOW))
                .when(report(REASONS))
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        QuestionReportEvent.QuestionReportedEvent.class,
                        event -> !REPORT.equals(((QuestionReportEvent.QuestionReportedEvent) event).reportId())));
    }

    private static QuestionReportCommand.ReportQuestionCommand report(QuestionReportReasons reasons) {
        return new QuestionReportCommand.ReportQuestionCommand(THREAD, QUESTION, TOPIC, CREATOR, REPORTER,
                new GameIdentifier("game-1"), reasons, null, Language.FR, SNAPSHOT, NOW);
    }

    private static QuestionReportEvent.QuestionReportedEvent reported() {
        return new QuestionReportEvent.QuestionReportedEvent(THREAD, REPORT, QUESTION, TOPIC, CREATOR, REPORTER,
                new GameIdentifier("game-1"), REASONS, null, Language.FR, SNAPSHOT,
                NOW);
    }
}
