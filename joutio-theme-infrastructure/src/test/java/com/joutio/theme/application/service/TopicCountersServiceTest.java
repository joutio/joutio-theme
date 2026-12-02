package com.joutio.theme.application.service;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.Question;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionReport;
import com.joutio.theme.domain.model.QuestionReportReason;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.QuestionReportSummary;
import com.joutio.theme.domain.model.QuestionReportSummaryPage;
import com.joutio.theme.domain.model.QuestionReportsEventResponse;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicQueueResponse;
import com.joutio.theme.domain.model.TopicStatsResponse;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.ListVersionPort;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import com.joutio.theme.domain.query.QuestionReportQuery;
import com.joutio.theme.domain.query.TopicQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TopicCountersServiceTest {

    private static final Instant AT = Instant.parse("2026-12-01T10:00:00Z");

    private final QuestionRepositoryPort questions = mock(QuestionRepositoryPort.class);
    private final QuestionReportRepositoryPort reports = mock(QuestionReportRepositoryPort.class);
    private final TopicTeamRepositoryPort teams = mock(TopicTeamRepositoryPort.class);
    private final TopicRepositoryPort topics = mock(TopicRepositoryPort.class);
    private final ListVersionPort versions = mock(ListVersionPort.class);
    private final QueryUpdateEmitter emitter = mock(QueryUpdateEmitter.class);
    private final TopicCountersService service = new TopicCountersService(questions, reports, teams, topics, versions, emitter);

    @Test
    void queue_countsPendingReportedAndSuspended() {
        counts(2, 3, 1);
        when(versions.current("topic-queue", "t1")).thenReturn(7L);

        var queue = service.queue("t1");

        assertThat(queue.pending()).isEqualTo(2);
        assertThat(queue.reportedQuestions()).isEqualTo(3);
        assertThat(queue.suspended()).isEqualTo(1);
        assertThat(queue.version()).isEqualTo(7);
    }

    @Test
    @SuppressWarnings("unchecked")
    void queueChanged_emitsTheWholeQueue() {
        counts(1, 0, 0);
        when(versions.increment("topic-queue", "t1")).thenReturn(8L);

        service.queueChanged("t1", AT);

        ArgumentCaptor<Object> value = ArgumentCaptor.forClass(Object.class);
        verify(emitter).emit(eq(TopicQuery.GetTopicQueueQuery.class), any(Predicate.class), value.capture());
        assertThat(value.getValue()).isEqualTo(new TopicQueueResponse("t1", 1, 0, 0, 8));
    }

    @Test
    @SuppressWarnings("unchecked")
    void statsChanged_emitsTheWholeStats() {
        when(topics.findById("t1")).thenReturn(Optional.of(Topic.builder().topicId("t1").followersCounter(4)
                .gamesCounter(9).questionsCounter(Map.of(QuestionStatus.APPROVED, 12)).build()));
        when(versions.increment("topic-stats", "t1")).thenReturn(2L);

        service.statsChanged("t1", AT);

        ArgumentCaptor<Object> value = ArgumentCaptor.forClass(Object.class);
        verify(emitter).emit(eq(TopicQuery.GetTopicStatsQuery.class), any(Predicate.class), value.capture());
        assertThat(value.getValue()).isEqualTo(new TopicStatsResponse("t1", 4, 12, 9, 2));
    }

    @Test
    @SuppressWarnings("unchecked")
    void questionChanged_upsertsAReportedQuestion() {
        counts(0, 1, 0);
        when(questions.findById("q1")).thenReturn(Optional.of(question()));
        when(reports.findByQuestionId("q1")).thenReturn(List.of(report("r1", QuestionReportStatus.OPEN)));
        when(versions.increment(any(), eq("t1"))).thenReturn(3L);

        service.questionChanged("t1", "q1", AT);

        ArgumentCaptor<EventEnvelope> event = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(emitter).emit(eq(QuestionReportQuery.GetQuestionReportsQuery.class), any(Predicate.class),
                event.capture());
        var upserted = (QuestionReportsEventResponse.Upserted) event.getValue().payload();
        assertThat(upserted.question().question().questionId()).isEqualTo("q1");
        assertThat(upserted.question().reports()).extracting("reportId").containsExactly("r1");
    }

    @Test
    @SuppressWarnings("unchecked")
    void questionChanged_removesAQuestionWithoutOpenReport() {
        counts(0, 0, 0);
        when(questions.findById("q1")).thenReturn(Optional.of(question()));
        when(reports.findByQuestionId("q1")).thenReturn(List.of(report("r1", QuestionReportStatus.RESOLVED)));
        when(versions.increment(any(), eq("t1"))).thenReturn(4L);

        service.questionChanged("t1", "q1", AT);

        ArgumentCaptor<EventEnvelope> event = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(emitter).emit(eq(QuestionReportQuery.GetQuestionReportsQuery.class), any(Predicate.class),
                event.capture());
        assertThat(event.getValue().payload()).isEqualTo(new QuestionReportsEventResponse.Removed("q1"));
    }

    @Test
    void questionReports_isReservedToCreatorAndAdmins() {
        when(teams.members("t1")).thenReturn(Map.of("writer", TopicTeamRole.WRITER));

        assertThatThrownBy(() -> service.questionReports("writer", "t1"))
                .isInstanceOf(TopicProblems.TopicNotOwnerProblem.class);
    }

    @Test
    void questionReports_listsOpenEntriesForAnAdmin() {
        when(teams.members("t1")).thenReturn(Map.of("admin", TopicTeamRole.ADMIN));
        when(reports.findSummaryPage(any(), any(), anyInt(), anyInt())).thenReturn(new QuestionReportSummaryPage(
                List.of(new QuestionReportSummary("q1", "t1", 1, 1, AT)), 1));
        when(questions.findById("q1")).thenReturn(Optional.of(question()));
        when(reports.findByQuestionId("q1")).thenReturn(List.of(report("r1", QuestionReportStatus.OPEN)));

        var file = service.questionReports("admin", "t1");

        assertThat(file.questions()).extracting(entry -> entry.question().questionId()).containsExactly("q1");
    }

    private void counts(int pending, int reported, int suspended) {
        when(questions.countByTopicIdAndStatus("t1", QuestionStatus.PENDING)).thenReturn(pending);
        when(questions.countByTopicIdAndStatus("t1", QuestionStatus.SUSPENDED)).thenReturn(suspended);
        when(reports.findSummaryPage(any(), any(), eq(0), eq(1)))
                .thenReturn(new QuestionReportSummaryPage(List.of(), reported));
    }

    private static QuestionReport report(String id, QuestionReportStatus status) {
        return QuestionReport.builder()
                .reportId(id)
                .questionId("q1")
                .topicId("t1")
                .reporterId("reporter")
                .reasons(Set.of(QuestionReportReason.ANSWERS))
                .status(status)
                .createdAt(AT)
                .reviewedAt(status == QuestionReportStatus.OPEN ? null : AT)
                .build();
    }

    private static Question question() {
        return Question.builder()
                .questionId("q1")
                .topicId("t1")
                .contents(Map.of(Language.FR, new QuestionContent(Language.FR, "Capitale ?",
                        Map.of(QuestionChoice.A, "Paris", QuestionChoice.B, "Lyon", QuestionChoice.C, "Nice",
                                QuestionChoice.D, "Lille"), null)))
                .correctAnswer(QuestionChoice.A)
                .status(QuestionStatus.APPROVED)
                .creatorId("creator")
                .createdAt(AT)
                .build();
    }
}
