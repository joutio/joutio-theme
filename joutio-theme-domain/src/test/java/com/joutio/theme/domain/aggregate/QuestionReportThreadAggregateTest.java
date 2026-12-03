package com.joutio.theme.domain.aggregate;

import com.joutio.axon.test.JoutioAxonMatchers;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.command.QuestionReportCommand;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.model.QuestionReportReason;
import com.joutio.theme.domain.model.QuestionReportResolution;
import com.joutio.theme.domain.model.QuestionReportResult;
import com.joutio.theme.domain.model.QuestionReportRules;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.QuestionReportSnapshotSource;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestionReportThreadAggregateTest {

    private static final Instant NOW = Instant.parse("2026-10-17T10:00:00Z");
    private static final String THREAD = QuestionReportRules.threadId("question-1");

    private final AggregateTestFixture<QuestionReportThreadAggregate> fixture =
            new AggregateTestFixture<>(QuestionReportThreadAggregate.class);

    {
        fixture.registerInjectableResource(org.mockito.Mockito.mock(TopicTeamRepositoryPort.class));
    }

    @Test
    void report_createsAnOpenReport() {
        fixture.givenNoPriorActivity()
                .when(reportCommand())
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        QuestionReportEvent.QuestionReportedEvent.class,
                        event -> {
                            QuestionReportEvent.QuestionReportedEvent reported =
                                    (QuestionReportEvent.QuestionReportedEvent) event;
                            return THREAD.equals(reported.threadId())
                                    && "question-1".equals(reported.questionId())
                                    && "reporter-1".equals(reported.reporterId());
                        }))
                .expectResultMessagePayloadMatching(
                        org.hamcrest.Matchers.instanceOf(QuestionReportResult.class));
    }

    @Test
    void report_isIdempotentWhileAnOpenReportExists() {
        fixture.given(reported("report-1"))
                .when(reportCommand())
                .expectNoEvents()
                .expectResultMessagePayload(new QuestionReportResult("report-1", false));
    }

    @Test
    void resolve_closesTheReport() {
        fixture.given(reported("report-1"))
                .when(new QuestionReportCommand.ResolveQuestionReportCommand(
                        THREAD, "report-1", QuestionReportResolution.RESOLVED,
                        Requester.staff("admin-1"), "Corrigé", NOW.plusSeconds(60)))
                .expectEvents(new QuestionReportEvent.QuestionReportReviewedEvent(
                        THREAD, "report-1", "question-1", "topic-1", QuestionReportStatus.RESOLVED,
                        "admin-1", "Corrigé", NOW.plusSeconds(60), 0));
    }

    @Test
    void report_afterResolution_opensANewReport() {
        fixture.given(
                        reported("report-1"),
                        new QuestionReportEvent.QuestionReportReviewedEvent(
                                THREAD, "report-1", "question-1", "topic-1", QuestionReportStatus.RESOLVED,
                                "admin-1", "Corrigé", NOW.plusSeconds(60), 0))
                .when(reportCommand())
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        QuestionReportEvent.QuestionReportedEvent.class,
                        event -> !"report-1".equals(
                                ((QuestionReportEvent.QuestionReportedEvent) event).reportId())))
                .expectResultMessagePayloadMatching(
                        org.hamcrest.Matchers.instanceOf(QuestionReportResult.class));
    }

    @Test
    void report_byAnotherPlayer_opensASecondReport() {
        fixture.given(reported("report-1"))
                .when(reportCommand("reporter-2"))
                .expectEventsMatching(JoutioAxonMatchers.singlePayloadMatching(
                        QuestionReportEvent.QuestionReportedEvent.class,
                        event -> "reporter-2".equals(
                                ((QuestionReportEvent.QuestionReportedEvent) event).reporterId())));
    }

    @Test
    void resolve_countsTheReportsStillOpen() {
        fixture.given(reported("report-1"), reported("report-2", "reporter-2"))
                .when(new QuestionReportCommand.ResolveQuestionReportCommand(
                        THREAD, "report-1", QuestionReportResolution.RESOLVED,
                        Requester.staff("admin-1"), "Corrigé", NOW.plusSeconds(60)))
                .expectEvents(new QuestionReportEvent.QuestionReportReviewedEvent(
                        THREAD, "report-1", "question-1", "topic-1", QuestionReportStatus.RESOLVED,
                        "admin-1", "Corrigé", NOW.plusSeconds(60), 1));
    }

    @Test
    void threadId_isOnePerQuestion() {
        assertEquals("reports:q", QuestionReportRules.threadId("q"));
    }

    private static QuestionReportEvent.QuestionReportedEvent reported(String reportId) {
        return reported(reportId, "reporter-1");
    }

    private static QuestionReportEvent.QuestionReportedEvent reported(String reportId, String reporterId) {
        return new QuestionReportEvent.QuestionReportedEvent(
                THREAD, reportId, "question-1", "topic-1", "creator-1",
                reporterId, "game-1", Set.of(QuestionReportReason.ANSWERS),
                null, Language.FR, snapshot(), NOW);
    }

    private static QuestionReportCommand.ReportQuestionCommand reportCommand() {
        return reportCommand("reporter-1");
    }

    private static QuestionReportCommand.ReportQuestionCommand reportCommand(String reporterId) {
        return new QuestionReportCommand.ReportQuestionCommand(
                THREAD, "question-1", "topic-1", "creator-1", reporterId, "game-1",
                Set.of(QuestionReportReason.ANSWERS), "La bonne réponse est fausse",
                Language.FR, snapshot(), NOW);
    }

    private static QuestionReportSnapshot snapshot() {
        return new QuestionReportSnapshot(
                "Capitale de la France ?", null, Map.of("A", "Paris", "B", "Lyon"),
                Map.of(), "A", "fr", QuestionReportSnapshotSource.PLAYED);
    }
}
