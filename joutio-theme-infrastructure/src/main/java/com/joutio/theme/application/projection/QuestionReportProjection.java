package com.joutio.theme.application.projection;

import com.joutio.theme.application.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.application.service.QuestionReportCounts;
import com.joutio.theme.application.service.WorkshopChanges;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.query.QuestionReport;
import com.joutio.theme.domain.query.QuestionReportQuery.GetQuestionReportThreadQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read model des signalements ({@code question_report}) et de leurs compteurs par question
 * ({@code question_report_count}, recomptés depuis les signalements). Chaque fait pousse le fil entier de sa question
 * ({@link GetQuestionReportThreadQuery}).
 */
@Component
@Order(0)
@ProcessingGroup("theme-projection")
public class QuestionReportProjection {

    private final QuestionReportRepositoryPort reports;
    private final QuestionReportCounts counts;
    private final WorkshopChanges workshops;

    public QuestionReportProjection(QuestionReportRepositoryPort reports,
                                    QuestionReportCounts counts,
                                    WorkshopChanges workshops) {
        this.reports = reports;
        this.counts = counts;
        this.workshops = workshops;
    }

    @EventHandler
    @Transactional
    public void on(QuestionReportEvent.QuestionReportedEvent event, @SequenceNumber long sequence) {
        reports.save(QuestionReport.reported(event, sequence));
        recount(event);
        workshops.notifyTeam(event.topicId());
    }

    @EventHandler
    @Transactional
    public void on(QuestionReportEvent event, @SequenceNumber long sequence) {
        QuestionReport report = reports.findById(event.reportId()).orElseThrow();
        reports.save(report.apply(event, sequence));
        recount(event);
        workshops.notifyTeam(event.topicId());
    }

    private void recount(QuestionReportEvent event) {
        counts.recount(event.questionId(), event.topicId());
    }
}
