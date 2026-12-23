package com.joutio.theme.application.service;

import com.joutio.theme.application.port.out.QuestionReportCountRepositoryPort;
import com.joutio.theme.application.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.query.QuestionReport;
import com.joutio.theme.domain.query.QuestionReportCount;
import org.jmolecules.ddd.annotation.Service;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/** Les signalements d'une question, recomptés depuis {@code question_report}. */
@Service
@Component
public class QuestionReportCounts {

    private final QuestionReportRepositoryPort reports;
    private final QuestionReportCountRepositoryPort counts;

    public QuestionReportCounts(QuestionReportRepositoryPort reports, QuestionReportCountRepositoryPort counts) {
        this.reports = reports;
        this.counts = counts;
    }

    public void recount(QuestionIdentifier questionId, TopicIdentifier topicId) {
        List<QuestionReport> all = reports.findByQuestion(questionId);
        if (all.isEmpty()) {
            counts.delete(questionId);
            return;
        }
        int open = 0;
        Instant lastReportedAt = null;
        for (QuestionReport report : all) {
            if (report.open()) {
                open++;
            }
            if (lastReportedAt == null || report.createdAt().isAfter(lastReportedAt)) {
                lastReportedAt = report.createdAt();
            }
        }
        counts.save(new QuestionReportCount(questionId, topicId, open, all.size(), lastReportedAt));
    }
}
