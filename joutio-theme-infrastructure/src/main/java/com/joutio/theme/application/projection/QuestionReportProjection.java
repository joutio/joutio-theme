package com.joutio.theme.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.model.QuestionReport;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.query.QuestionReportQuery.GetQuestionReportThreadQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Projection des signalements : une ligne par signalement, versionnée par la séquence du fil de sa question, puis
 * l'événement émis à {@link GetQuestionReportThreadQuery}. La suspension automatique vit dans
 * {@code QuestionReportSuspensionPolicy}, qui n'est pas rejouée.
 */
@Component
@ProcessingGroup("theme-projection")
public class QuestionReportProjection {

    private final QuestionReportRepositoryPort reportRepository;
    private final QueryUpdateEmitter emitter;

    public QuestionReportProjection(QuestionReportRepositoryPort reportRepository, QueryUpdateEmitter emitter) {
        this.reportRepository = reportRepository;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(QuestionReportEvent.QuestionReportedEvent event, @SequenceNumber long sequence,
                   @Timestamp Instant at) {
        reportRepository.save(QuestionReport.builder()
                .reportId(event.reportId())
                .threadId(event.threadId())
                .questionId(event.questionId())
                .topicId(event.topicId())
                .reporterId(event.reporterId())
                .gameId(event.gameId())
                .reasons(event.reasons())
                .comment(event.comment())
                .language(event.language())
                .snapshot(event.snapshot())
                .status(QuestionReportStatus.OPEN)
                .createdAt(event.reportedAt())
                .version(sequence)
                .build());
        emit(event.questionId(), event, sequence, at);
    }

    @EventHandler
    @Transactional
    public void on(QuestionReportEvent.QuestionReportReviewedEvent event, @SequenceNumber long sequence,
                   @Timestamp Instant at) {
        reportRepository.findById(event.reportId()).ifPresent(report -> reportRepository.save(report.toBuilder()
                .status(event.status())
                .reviewedBy(event.reviewerId())
                .reviewedAt(event.reviewedAt())
                .resolutionNote(event.note())
                .version(sequence)
                .build()));
        emit(event.questionId(), event, sequence, at);
    }

    private void emit(String questionId, QuestionReportEvent event, long sequence, Instant at) {
        emitter.emit(GetQuestionReportThreadQuery.class, query -> query.questionId().equals(questionId),
                EventEnvelope.of(questionId, sequence, at, event));
    }
}
