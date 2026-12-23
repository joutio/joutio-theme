package com.joutio.theme.application.policy;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.application.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.application.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.command.QuestionCommand;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportThreadIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionAutoSuspension;
import com.joutio.theme.domain.model.QuestionReportReason;
import com.joutio.theme.domain.model.QuestionReportReasons;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.QuestionReport;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QuestionReportSuspensionPolicyTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final QuestionIdentifier QUESTION = new QuestionIdentifier("question-1");
    private static final TopicIdentifier TOPIC = new TopicIdentifier("topic-1");

    private final QuestionReportRepositoryPort reports = mock(QuestionReportRepositoryPort.class);
    private final QuestionRepositoryPort questions = mock(QuestionRepositoryPort.class);
    private final CommandGateway commands = mock(CommandGateway.class);
    private final QuestionReportSuspensionPolicy policy = new QuestionReportSuspensionPolicy(reports, questions,
            commands, new QuestionAutoSuspension(true, 3, Duration.ofDays(7)));

    @Test
    void thirdDistinctReporter_suspendsTheQuestion() {
        approved();
        when(reports.findByQuestionSince(any(), any())).thenReturn(List.of(
                report("a", QuestionReportStatus.OPEN),
                report("b", QuestionReportStatus.DISMISSED)));

        policy.on(reported("c"));

        verify(commands).send(isA(QuestionCommand.SuspendQuestionCommand.class));
    }

    @Test
    void resolvedReports_doNotCount() {
        approved();
        when(reports.findByQuestionSince(any(), any())).thenReturn(List.of(
                report("a", QuestionReportStatus.OPEN),
                report("b", QuestionReportStatus.RESOLVED)));

        policy.on(reported("c"));

        verify(commands, never()).send(any());
    }

    @Test
    void sameReporterTwice_countsOnce() {
        approved();
        when(reports.findByQuestionSince(any(), any())).thenReturn(List.of(
                report("a", QuestionReportStatus.OPEN),
                report("c", QuestionReportStatus.DISMISSED)));

        policy.on(reported("c"));

        verify(commands, never()).send(any());
    }

    private void approved() {
        Question question = Question.builder()
                .questionId(QUESTION)
                .topicId(TOPIC)
                .status(QuestionStatus.APPROVED)
                .build();
        when(questions.findById(QUESTION)).thenReturn(Optional.of(question));
    }

    private static QuestionReport report(String reporter, QuestionReportStatus status) {
        return QuestionReport.builder()
                .reportId(new QuestionReportIdentifier("report-" + reporter))
                .questionId(QUESTION)
                .reporterId(new PlayerIdentifier(reporter))
                .status(status)
                .createdAt(NOW)
                .build();
    }

    private static QuestionReportEvent.QuestionReportedEvent reported(String reporter) {
        return new QuestionReportEvent.QuestionReportedEvent(
                QuestionReportThreadIdentifier.of(QUESTION),
                new QuestionReportIdentifier("report-new"),
                QUESTION,
                TOPIC,
                new PlayerIdentifier("creator"),
                new PlayerIdentifier(reporter),
                null,
                new QuestionReportReasons(Set.of(QuestionReportReason.ANSWERS)),
                null,
                Language.FR,
                null,
                NOW);
    }
}
