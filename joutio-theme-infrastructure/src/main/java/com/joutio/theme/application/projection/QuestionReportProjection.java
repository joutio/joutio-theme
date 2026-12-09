package com.joutio.theme.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.application.service.QuestionReportCounts;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.query.QuestionReport;
import com.joutio.theme.domain.query.QuestionReportQuery.GetQuestionReportQuery;
import com.joutio.theme.domain.query.QuestionReportQuery.GetQuestionReportThreadQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Read model des signalements ({@code question_report}) et de leurs compteurs par question
 * ({@code question_report_count}, recomptés depuis les signalements). Chaque fait est émis au fil de sa question
 * ({@link GetQuestionReportThreadQuery}) et au signalement ({@link GetQuestionReportQuery}).
 */
@Component
@Order(0)
@ProcessingGroup("theme-projection")
public class QuestionReportProjection {

    private final QuestionReportRepositoryPort reports;
    private final QuestionReportCounts counts;
    private final QueryUpdateEmitter emitter;

    public QuestionReportProjection(QuestionReportRepositoryPort reports,
                                    QuestionReportCounts counts,
                                    QueryUpdateEmitter emitter) {
        this.reports = reports;
        this.counts = counts;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(QuestionReportEvent.QuestionReportedEvent event, @SequenceNumber long sequence,
                   @Timestamp Instant at) {
        reports.save(QuestionReport.reported(event, sequence));
        recount(event);
        emit(event, sequence, at);
    }

    @EventHandler
    @Transactional
    public void on(QuestionReportEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        QuestionReport report = reports.findById(event.reportId()).orElseThrow();
        reports.save(report.apply(event, sequence));
        recount(event);
        emit(event, sequence, at);
    }

    private void recount(QuestionReportEvent event) {
        counts.recount(event.questionId(), event.topicId());
    }

    private void emit(QuestionReportEvent event, long sequence, Instant at) {
        EventEnvelope envelope = EventEnvelope.of(event.threadId().value(), sequence, at, event);
        emitter.emit(GetQuestionReportThreadQuery.class,
                query -> query.questionId().equals(event.questionId()),
                envelope);
        emitter.emit(GetQuestionReportQuery.class, query -> query.reportId().equals(event.reportId()), envelope);
    }
}
