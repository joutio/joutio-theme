package com.joutio.theme.application.projection;

import com.joutio.theme.application.service.TopicCountersService;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Signale à {@link TopicCountersService} ce qui peut changer la file d'un sujet : le statut d'une question
 * (compteurs), un signalement ouvert ou clos, l'édition d'une question signalée (son entrée dans la file des
 * signalements). Le calcul et l'émission ont lieu au commit, une fois écrits les read models.
 */
@Component
@ProcessingGroup("theme-projection")
public class TopicQueueProjection {

    private final TopicCountersService counters;
    private final QuestionReportRepositoryPort reports;

    public TopicQueueProjection(TopicCountersService counters, QuestionReportRepositoryPort reports) {
        this.counters = counters;
        this.reports = reports;
    }

    @EventHandler
    public void on(QuestionEvent.QuestionCreatedEvent event) {
        counters.queueChanged(event.topicId(), event.createdAt());
    }

    @EventHandler
    public void on(QuestionEvent.QuestionStatusChangedEvent event) {
        changed(event.questionId(), event.topicId(), event.changedAt());
    }

    @EventHandler
    public void on(QuestionEvent.QuestionDeletedEvent event) {
        changed(event.questionId(), event.topicId(), event.deletedAt());
    }

    /** Une édition ne change que l'entrée d'une question signalée. */
    @EventHandler
    public void on(QuestionEvent.QuestionEditedEvent event) {
        if (reported(event.questionId())) {
            counters.questionChanged(event.topicId(), event.questionId(), event.editedAt());
        }
    }

    @EventHandler
    public void on(QuestionReportEvent.QuestionReportedEvent event) {
        counters.questionChanged(event.topicId(), event.questionId(), event.reportedAt());
    }

    @EventHandler
    public void on(QuestionReportEvent.QuestionReportReviewedEvent event) {
        reports.findById(event.reportId()).ifPresent(report ->
                counters.questionChanged(report.topicId(), report.questionId(), event.reviewedAt()));
    }

    /** Statut ou suppression : les compteurs du sujet, et l'entrée de la question si elle est signalée. */
    private void changed(String questionId, String topicId, Instant at) {
        if (reported(questionId)) {
            counters.questionChanged(topicId, questionId, at);
        } else {
            counters.queueChanged(topicId, at);
        }
    }

    private boolean reported(String questionId) {
        return !reports.findOpenByQuestionId(questionId).isEmpty();
    }
}
