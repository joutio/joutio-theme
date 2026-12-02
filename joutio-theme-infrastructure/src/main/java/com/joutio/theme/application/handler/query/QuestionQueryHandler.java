package com.joutio.theme.application.handler.query;

import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.QuestionEditorResponse;
import com.joutio.theme.domain.model.QuestionReportCount;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import java.util.Comparator;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.model.Question;
import com.joutio.theme.domain.model.QuestionLanguageCoverage;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.query.QuestionQuery;

import org.axonframework.queryhandling.QueryHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Component
public class QuestionQueryHandler {

    private static final Logger logger = LoggerFactory.getLogger(QuestionQueryHandler.class);

    private final com.joutio.theme.domain.port.out.TopicRepositoryPort topics;
    private final QuestionRepositoryPort questionRepositoryPort;
    private final TopicTeamRepositoryPort teams;
    private final QuestionReportRepositoryPort reports;

    public QuestionQueryHandler(
            QuestionRepositoryPort questionRepositoryPort,
            com.joutio.theme.domain.port.out.TopicRepositoryPort topics,
            TopicTeamRepositoryPort teams,
            QuestionReportRepositoryPort reports) {
        this.teams = teams;
        this.reports = reports;
        this.topics = topics;
        this.questionRepositoryPort = questionRepositoryPort;
    }

    @QueryHandler
    public Question handle(QuestionQuery.GetQuestionByIdQuery query) {
        return questionRepositoryPort
                .findById(query.questionId())
                .orElseThrow(
                        () -> new QuestionProblems.QuestionNotFoundProblem(query.questionId()));
    }

    @QueryHandler
    public List<Question> handle(QuestionQuery.GetQuestionsByTopicIdQuery query) {
        return questionRepositoryPort.findByTopicId(query.topicId());
    }

    @QueryHandler
    public List<Question> handle(QuestionQuery.GetRandomApprovedQuestionsQuery query) {
        var topic = topics.findById(query.topicId()).orElse(null);
        if (topic == null) {
            logger.warn("Tirage refusé, sujet introuvable: topicId={}", query.topicId());
            throw new com.joutio.theme.domain.exception.TopicProblems.TopicNotFoundProblem(
                    query.topicId());
        }
        if (topic.status() != com.joutio.theme.domain.model.TopicStatus.PUBLISHED) {
            logger.warn(
                    "Tirage refusé, sujet non publié: topicId={}, status={}",
                    query.topicId(),
                    topic.status());
            throw new com.joutio.theme.domain.exception.TopicProblems.TopicUnavailableProblem(
                    query.topicId());
        }
        return questionRepositoryPort.findRandomApprovedByTopicId(
                query.topicId(),
                query.count(),
                query.languages(),
                query.difficulties(),
                query.excludeQuestionIds());
    }

    @QueryHandler
    public Integer handle(QuestionQuery.CountApprovedQuestionsByTopicAndLanguagesQuery query) {
        return questionRepositoryPort.countApprovedByTopicAndLanguages(
                query.topicId(), query.languages());
    }

    /**
     * Couverture de toutes les combinaisons non vides des langues supportées : la façade prépare
     * ainsi une photo locale au ticket d'appariement (les événements de la saga restent
     * auto-suffisants, aucune query dans un handler de saga).
     */
    @QueryHandler
    public List<QuestionLanguageCoverage> handle(
            QuestionQuery.GetTopicLanguageCoverageQuery query) {
        return nonEmptyLanguageCombinations().stream()
                .map(
                        languages ->
                                new QuestionLanguageCoverage(
                                        languages,
                                        questionRepositoryPort.countApprovedByTopicAndLanguages(
                                                query.topicId(), languages)))
                .toList();
    }

    private static List<Set<Language>> nonEmptyLanguageCombinations() {
        Language[] languages = Language.values();
        List<Set<Language>> combinations = new ArrayList<>();
        for (int mask = 1; mask < (1 << languages.length); mask++) {
            Set<Language> combination = EnumSet.noneOf(Language.class);
            for (int index = 0; index < languages.length; index++) {
                if ((mask & (1 << index)) != 0) {
                    combination.add(languages[index]);
                }
            }
            combinations.add(Set.copyOf(combination));
        }
        return combinations;
    }

    @QueryHandler
    public SearchResponse<Question> handle(QuestionQuery.QuestionSearchQuery query) {
        return questionRepositoryPort.findAll(query.request());
    }

    @QueryHandler
    public List<QuestionEditorResponse> handle(QuestionQuery.GetTopicQuestionsQuery query) {
        Requester viewer = query.viewer();
        TopicPermissions permissions = viewer.permissions(viewer.staff() ? null
                : teams.members(query.topicId()).get(viewer.userId()));
        if (!permissions.canContribute()) {
            throw new TopicProblems.TopicNotOwnerProblem(query.topicId(), viewer.userId());
        }
        List<Question> questions = questionRepositoryPort.findByTopicId(query.topicId()).stream()
                .filter(question -> permissions.canManage() || viewer.userId().equals(question.creatorId()))
                .sorted(Comparator.comparing(Question::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        if (questions.isEmpty()) {
            return List.of();
        }
        Map<String, QuestionReportCount> counts = reports.findCountsByQuestionIds(
                        questions.stream().map(Question::questionId).toList()).stream()
                .collect(Collectors.toMap(QuestionReportCount::questionId, Function.identity(), (first, _) -> first));
        return questions.stream()
                .map(question -> QuestionEditorResponse.of(question, counts.get(question.questionId())))
                .toList();
    }
}
