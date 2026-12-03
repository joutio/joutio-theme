package com.joutio.theme.application.handler.query;

import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.model.AdminQuestionDetailResponse;
import com.joutio.theme.domain.model.AdminTopicOptionResponse;
import com.joutio.theme.domain.model.Question;
import com.joutio.theme.domain.model.QuestionAdminPage;
import com.joutio.theme.domain.model.QuestionEditorPage;
import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.model.TopicPopularity;
import com.joutio.theme.domain.model.QuestionEditorResponse;
import com.joutio.theme.domain.model.QuestionReportCount;
import com.joutio.theme.domain.model.QuestionReportStats;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.QuestionReportSummary;
import com.joutio.theme.domain.model.QuestionReportSummaryPage;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.QuestionQuery;
import com.joutio.theme.domain.query.QuestionReportQuery;
import com.joutio.theme.domain.query.TopicQuery;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Lectures de la console ({@code ROLE_ADMIN}, avenant du 2026-12-02 de l'ADR 0002) : theme joint ses propres données
 * (questions, signalements, sujets) et sert chaque lecture d'une seule requête. Le nom d'un sujet et le pseudonyme
 * d'un signalant se composent dans la console depuis les ressources {@code topic} et {@code profile}.
 */
@Component
public class QuestionAdminQueryHandler {

    private final QuestionRepositoryPort questions;
    private final QuestionReportRepositoryPort reports;
    private final TopicRepositoryPort topics;
    private final TopicPopularityRepositoryPort popularities;

    public QuestionAdminQueryHandler(QuestionRepositoryPort questions, QuestionReportRepositoryPort reports,
                                     TopicRepositoryPort topics, TopicPopularityRepositoryPort popularities) {
        this.questions = questions;
        this.reports = reports;
        this.topics = topics;
        this.popularities = popularities;
    }

    @QueryHandler
    public QuestionEditorPage handle(QuestionQuery.GetQuestionAdminPageQuery query) {
        QuestionAdminPage page = questions.findAdminPage(query.filter(), query.sort(), query.page(), query.size());
        Map<String, QuestionReportCount> counts = counts(page.questions().stream().map(Question::questionId).toList());
        return QuestionEditorPage.of(page.questions().stream()
                        .map(question -> QuestionEditorResponse.of(question, counts.get(question.questionId())))
                        .toList(),
                query.page(), query.size(), page.totalElements());
    }

    @QueryHandler
    public QuestionEditorPage handle(QuestionReportQuery.GetReportedQuestionPageQuery query) {
        QuestionReportSummaryPage page = reports.findSummaryPage(query.filter(), query.sort(), query.page(),
                query.size());
        Map<String, Question> byId = questions.findByIds(page.content().stream()
                        .map(QuestionReportSummary::questionId).toList()).stream()
                .collect(Collectors.toMap(Question::questionId, Function.identity(), (first, _) -> first));
        List<QuestionEditorResponse> content = page.content().stream()
                .map(summary -> {
                    Question question = byId.get(summary.questionId());
                    return question == null ? null : QuestionEditorResponse.of(question, new QuestionReportCount(
                            summary.questionId(), summary.openCount(), summary.totalCount(),
                            summary.lastReportedAt()));
                })
                .filter(Objects::nonNull)
                .toList();
        return QuestionEditorPage.of(content, query.page(), query.size(), page.totalElements());
    }

    @QueryHandler
    public AdminQuestionDetailResponse handle(QuestionQuery.GetQuestionAdminDetailQuery query) {
        Question question = questions.findById(query.questionId())
                .orElseThrow(() -> new QuestionProblems.QuestionNotFoundProblem(query.questionId()));
        return AdminQuestionDetailResponse.of(question, reports.findByQuestionId(query.questionId()));
    }

    @QueryHandler
    public QuestionReportStats handle(QuestionReportQuery.GetQuestionReportStatsQuery query) {
        return new QuestionReportStats(
                reports.countByStatus(QuestionReportStatus.OPEN),
                reports.countDistinctQuestionIdByStatus(QuestionReportStatus.OPEN),
                questions.countSuspended(),
                questions.countArchived());
    }

    @QueryHandler
    public List<AdminTopicOptionResponse> handle(TopicQuery.GetAdminTopicOptionsQuery query) {
        List<Topic> all = topics.findAllForAdmin();
        Map<String, TopicPopularity> popularity = popularities.findAllById(all.stream().map(Topic::topicId).toList());
        return all.stream().map(topic -> AdminTopicOptionResponse.of(topic, popularity.get(topic.topicId()))).toList();
    }

    private Map<String, QuestionReportCount> counts(List<String> questionIds) {
        if (questionIds.isEmpty()) {
            return Map.of();
        }
        return reports.findCountsByQuestionIds(questionIds).stream()
                .collect(Collectors.toMap(QuestionReportCount::questionId, Function.identity(), (first, _) -> first));
    }
}
