package com.joutio.theme.application.handler.query;

import com.joutio.microservice.core.domain.model.search.FilterOperator;
import com.joutio.microservice.core.domain.model.search.SortDirection;
import com.joutio.microservice.core.infrastructure.in.api.request.FilterRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.microservice.core.infrastructure.in.api.request.SortRequest;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.application.port.out.QuestionReportCountRepositoryPort;
import com.joutio.theme.application.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.application.port.out.QuestionRepositoryPort;
import com.joutio.theme.application.port.out.TopicRepositoryPort;
import com.joutio.theme.application.service.WorkshopViews;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.QuestionActionRules;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.query.EditorQuestion;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.QuestionQuery;
import com.joutio.theme.domain.query.QuestionReportCount;
import com.joutio.theme.domain.query.StaffQuestionDetail;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.domain.query.WorkshopQuestion;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Component
public class QuestionQueryHandler {

    private static final SortRequest NEWEST_FIRST = new SortRequest("createdAt", SortDirection.DESC);

    private final QuestionRepositoryPort questions;
    private final TopicRepositoryPort topics;
    private final QuestionReportRepositoryPort reports;
    private final QuestionReportCountRepositoryPort reportCounts;
    private final WorkshopViews workshops;

    public QuestionQueryHandler(QuestionRepositoryPort questions,
                                TopicRepositoryPort topics,
                                QuestionReportRepositoryPort reports,
                                QuestionReportCountRepositoryPort reportCounts,
                                WorkshopViews workshops) {
        this.questions = questions;
        this.topics = topics;
        this.reports = reports;
        this.reportCounts = reportCounts;
        this.workshops = workshops;
    }

    /**
     * Tirage : seules les questions approuvées qui ont un contenu dans toutes les langues demandées. Difficulté et
     * exclusions ne règlent que l'ordre : jamais jouée, puis difficulté cible, puis inconnue, puis le reste ; au
     * hasard à chaque rang.
     */
    @QueryHandler
    public List<Question> handle(QuestionQuery.GetRandomApprovedQuestionsQuery query) {
        Topic topic = topics.findById(query.topicId())
                .orElseThrow(() -> new TopicProblems.TopicNotFoundProblem(query.topicId().value()));
        if (topic.status() != TopicStatus.PUBLISHED) {
            throw new TopicProblems.TopicUnavailableProblem(query.topicId().value());
        }
        List<Question> candidates = new ArrayList<>();
        for (Question question : questions.findByTopicAndStatus(query.topicId(), QuestionStatus.APPROVED)) {
            if (question.contents().coverAll(query.languages())) {
                candidates.add(question);
            }
        }
        Collections.shuffle(candidates);
        Comparator<Question> preferred = Comparator
                .comparing((Question question) -> query.excludedQuestionIds().contains(question.questionId()))
                .thenComparing(question -> !hasTargetDifficulty(question, query.difficulties()))
                .thenComparing(question -> question.difficulty() != null);
        candidates.sort(preferred);
        return candidates.subList(0, Math.min(query.count(), candidates.size()));
    }

    /**
     * Les questions d'un sujet dans l'atelier : toutes pour un gestionnaire, les siennes pour un rédacteur ; chacune
     * avec ce que le lecteur peut en faire. Les plus récentes d'abord, sauf tri demandé.
     */
    @QueryHandler
    public SearchResponse<WorkshopQuestion> handle(QuestionQuery.GetEditorQuestionsQuery query) {
        RequesterRights viewer = workshops.viewer(query.viewerId());
        Topic topic = workshops.requireTopic(query.topicId());
        TopicPermissions permissions = workshops.requireContributor(topic, viewer);
        boolean frozen = workshops.frozenFor(topic, viewer);
        List<FilterRequest> filters = new ArrayList<>();
        if (query.request().filters() != null) {
            filters.addAll(query.request().filters());
        }
        filters.add(equalTo("topicId", topic.topicId().value()));
        if (!permissions.canManage()) {
            filters.add(equalTo("creatorId", viewer.playerId().value()));
        }
        List<SortRequest> sorts = query.request().sorts();
        if (sorts == null || sorts.isEmpty()) {
            sorts = List.of(NEWEST_FIRST);
        }
        SearchRequest restricted = new SearchRequest(query.request().query(), filters, sorts, query.request().page());
        return questions.searchEditorQuestions(restricted)
                .map(question -> workshopQuestion(question, permissions, viewer, frozen));
    }

    @QueryHandler
    public WorkshopQuestion handle(QuestionQuery.GetEditorQuestionQuery query) {
        EditorQuestion question = questions.findEditorQuestion(query.questionId())
                .orElseThrow(() -> new QuestionProblems.QuestionNotFoundProblem(query.questionId().value()));
        RequesterRights viewer = workshops.viewer(query.viewerId());
        Topic topic = workshops.requireTopic(question.topicId());
        TopicPermissions permissions = workshops.requireContributor(topic, viewer);
        if (!permissions.canManage() && !viewer.playerId().equals(question.creatorId())) {
            throw new TopicProblems.TopicNotOwnerProblem(topic.topicId().value(), viewer.playerId().value());
        }
        return workshopQuestion(question, permissions, viewer, workshops.frozenFor(topic, viewer));
    }

    @QueryHandler
    public SearchResponse<EditorQuestion> handle(QuestionQuery.SearchEditorQuestionsQuery query) {
        return questions.searchEditorQuestions(query.request());
    }

    @QueryHandler
    public StaffQuestionDetail handle(QuestionQuery.GetStaffQuestionDetailQuery query) {
        Question question = questions.findById(query.questionId())
                .orElseThrow(() -> new QuestionProblems.QuestionNotFoundProblem(query.questionId().value()));
        QuestionReportCount count = reportCounts.find(query.questionId())
                .orElseGet(() -> QuestionReportCount.none(question.questionId(), question.topicId()));
        return StaffQuestionDetail.of(question, count, reports.findByQuestion(query.questionId()));
    }

    private static boolean hasTargetDifficulty(Question question, Set<QuestionDifficulty> difficulties) {
        if (question.difficulty() == null) {
            return false;
        }
        return difficulties.contains(question.difficulty());
    }

    private static WorkshopQuestion workshopQuestion(EditorQuestion question,
                                                     TopicPermissions permissions,
                                                     RequesterRights viewer,
                                                     boolean frozen) {
        return new WorkshopQuestion(question, QuestionActionRules.allowed(
                permissions, viewer.playerId(), question.creatorId(), question.status(), frozen));
    }

    private static FilterRequest equalTo(String property, String value) {
        return new FilterRequest(property, FilterOperator.EQUALS, value, null, null);
    }
}
