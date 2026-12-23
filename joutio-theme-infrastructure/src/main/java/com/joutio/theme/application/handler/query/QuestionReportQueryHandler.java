package com.joutio.theme.application.handler.query;

import com.joutio.theme.application.port.out.QuestionReportCountRepositoryPort;
import com.joutio.theme.application.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.application.port.out.QuestionRepositoryPort;
import com.joutio.theme.application.service.WorkshopViews;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.query.EditorQuestion;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.QuestionReport;
import com.joutio.theme.domain.query.QuestionReportCount;
import com.joutio.theme.domain.query.QuestionReportQuery;
import com.joutio.theme.domain.query.QuestionReportStats;
import com.joutio.theme.domain.query.QuestionReportThread;
import com.joutio.theme.domain.query.ReportedQuestion;
import org.axonframework.queryhandling.QueryHandler;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class QuestionReportQueryHandler {

    /** Au-delà, l'équipe traite d'abord les questions signalées le plus récemment. */
    static final int MAX_REPORTED_QUESTIONS = 100;

    private final QuestionReportRepositoryPort reports;
    private final QuestionReportCountRepositoryPort reportCounts;
    private final QuestionRepositoryPort questions;
    private final WorkshopViews workshops;

    public QuestionReportQueryHandler(QuestionReportRepositoryPort reports,
                                      QuestionReportCountRepositoryPort reportCounts,
                                      QuestionRepositoryPort questions,
                                      WorkshopViews workshops) {
        this.reports = reports;
        this.reportCounts = reportCounts;
        this.questions = questions;
        this.workshops = workshops;
    }

    @QueryHandler
    public @Nullable QuestionReport handle(QuestionReportQuery.GetQuestionReportQuery query) {
        return reports.findById(query.reportId()).orElse(null);
    }

    @QueryHandler
    public QuestionReportStats handle(QuestionReportQuery.GetQuestionReportStatsQuery query) {
        return new QuestionReportStats(
                reports.countByStatus(QuestionReportStatus.OPEN),
                reportCounts.countOpen(),
                questions.countByStatus(QuestionStatus.SUSPENDED),
                questions.countByStatus(QuestionStatus.ARCHIVED));
    }

    /** Les questions du sujet avec un signalement ouvert, la plus récemment signalée d'abord. */
    @QueryHandler
    public List<ReportedQuestion> handle(QuestionReportQuery.GetReportedQuestionsQuery query) {
        requireManager(query.viewerId(), query.topicId());
        List<ReportedQuestion> reported = new ArrayList<>();
        for (QuestionReportCount count : reportCounts.findOpenByTopic(query.topicId(), MAX_REPORTED_QUESTIONS)) {
            Optional<Question> question = questions.findById(count.questionId());
            QuestionReportThread thread = QuestionReportThread.of(reports.findByQuestion(count.questionId()));
            if (question.isPresent() && thread != null) {
                reported.add(new ReportedQuestion(EditorQuestion.of(question.get(), count), thread));
            }
        }
        return reported;
    }

    /** Le fil des signalements d'une question, {@code null} sans signalement. */
    @QueryHandler
    public @Nullable QuestionReportThread handle(QuestionReportQuery.GetQuestionReportThreadQuery query) {
        QuestionReportThread thread = QuestionReportThread.of(reports.findByQuestion(query.questionId()));
        if (thread != null) {
            requireManager(query.viewerId(), thread.topicId());
        }
        return thread;
    }

    /** Réservée aux gestionnaires du sujet ({@code TopicPermissions.canManage}), comme le traitement. */
    private void requireManager(PlayerIdentifier viewerId, TopicIdentifier topicId) {
        workshops.requireManager(workshops.requireTopic(topicId), workshops.viewer(viewerId));
    }
}
