package com.joutio.theme.application.handler.query;

import com.joutio.theme.domain.exception.QuestionReportProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.QuestionEditorResponse;
import com.joutio.theme.domain.model.QuestionReport;
import com.joutio.theme.domain.model.QuestionReportCount;
import com.joutio.theme.domain.model.QuestionReportSort;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.QuestionReportSummaryFilter;
import com.joutio.theme.domain.model.QuestionReportThread;
import com.joutio.theme.domain.model.ReportedQuestion;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import com.joutio.theme.domain.query.QuestionReportQuery;
import org.axonframework.queryhandling.QueryHandler;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Component
public class QuestionReportQueryHandler {

    /** Au-delà, l'équipe traite d'abord les questions signalées le plus récemment. */
    static final int MAX_REPORTED_QUESTIONS = 100;

    private final QuestionReportRepositoryPort reportRepository;
    private final QuestionRepositoryPort questions;
    private final TopicTeamRepositoryPort teams;

    public QuestionReportQueryHandler(QuestionReportRepositoryPort reportRepository, QuestionRepositoryPort questions,
                                      TopicTeamRepositoryPort teams) {
        this.reportRepository = reportRepository;
        this.questions = questions;
        this.teams = teams;
    }

    @QueryHandler
    public QuestionReport handle(QuestionReportQuery.GetQuestionReportByIdQuery query) {
        return reportRepository.findById(query.reportId())
                .orElseThrow(() -> new QuestionReportProblems.QuestionReportNotFoundProblem(query.reportId()));
    }

    @QueryHandler
    public List<QuestionReport> handle(QuestionReportQuery.GetQuestionReportsByQuestionQuery query) {
        return reportRepository.findByQuestionId(query.questionId());
    }

    /** Les questions du sujet avec un signalement ouvert, la plus récemment signalée d'abord. */
    @QueryHandler
    public List<ReportedQuestion> handle(QuestionReportQuery.GetReportedQuestionsQuery query) {
        requireManager(query.viewerId(), query.topicId());
        return reportRepository.findSummaryPage(
                        new QuestionReportSummaryFilter(QuestionReportStatus.OPEN, query.topicId(), null),
                        QuestionReportSort.RECENT_REPORT, 0, MAX_REPORTED_QUESTIONS).content().stream()
                .map(summary -> reported(summary.questionId()))
                .filter(Objects::nonNull)
                .toList();
    }

    /** Le fil des signalements d'une question, {@code null} sans signalement. */
    @QueryHandler
    public @Nullable QuestionReportThread handle(QuestionReportQuery.GetQuestionReportThreadQuery query) {
        QuestionReportThread thread = QuestionReportThread.of(reportRepository.findByQuestionId(query.questionId()));
        if (thread != null) {
            requireManager(query.viewerId(), thread.topicId());
        }
        return thread;
    }

    private @Nullable ReportedQuestion reported(String questionId) {
        List<QuestionReport> reports = reportRepository.findByQuestionId(questionId);
        QuestionReportThread thread = QuestionReportThread.of(reports);
        if (thread == null) {
            return null;
        }
        int open = (int) reports.stream().filter(QuestionReport::open).count();
        Instant last = reports.stream().map(QuestionReport::createdAt).filter(Objects::nonNull)
                .max(Instant::compareTo).orElse(null);
        return questions.findById(questionId)
                .map(question -> new ReportedQuestion(QuestionEditorResponse.of(question,
                        new QuestionReportCount(questionId, open, reports.size(), last)), thread))
                .orElse(null);
    }

    /** Réservée au créateur et aux administrateurs du sujet. */
    private void requireManager(String viewerId, String topicId) {
        TopicTeamRole role = teams.members(topicId).get(viewerId);
        if (role != TopicTeamRole.CREATOR && role != TopicTeamRole.ADMIN) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId, viewerId);
        }
    }
}
