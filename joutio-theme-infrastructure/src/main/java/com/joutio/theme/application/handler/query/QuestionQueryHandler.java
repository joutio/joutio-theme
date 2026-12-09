package com.joutio.theme.application.handler.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.microservice.core.infrastructure.in.api.response.SearchResponse;
import com.joutio.theme.domain.exception.QuestionProblems;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.Requester;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.QuestionReportCountRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.EditorQuestion;
import com.joutio.theme.domain.query.Question;
import com.joutio.theme.domain.query.QuestionLanguageCoverage;
import com.joutio.theme.domain.query.QuestionQuery;
import com.joutio.theme.domain.query.QuestionReportCount;
import com.joutio.theme.domain.query.StaffQuestionDetail;
import com.joutio.theme.domain.query.Topic;
import org.axonframework.queryhandling.QueryHandler;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class QuestionQueryHandler {

    private final QuestionRepositoryPort questions;
    private final TopicRepositoryPort topics;
    private final QuestionReportRepositoryPort reports;
    private final QuestionReportCountRepositoryPort reportCounts;

    public QuestionQueryHandler(QuestionRepositoryPort questions,
                                TopicRepositoryPort topics,
                                QuestionReportRepositoryPort reports,
                                QuestionReportCountRepositoryPort reportCounts) {
        this.questions = questions;
        this.topics = topics;
        this.reports = reports;
        this.reportCounts = reportCounts;
    }

    @QueryHandler
    public @Nullable Question handle(QuestionQuery.GetQuestionQuery query) {
        return questions.findById(query.questionId()).orElse(null);
    }

    @QueryHandler
    public List<Question> handle(QuestionQuery.GetQuestionsByTopicQuery query) {
        return questions.findByTopic(query.topicId());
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
            if (question.contents().keySet().containsAll(query.languages())) {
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
     * Couverture de toutes les combinaisons non vides des langues : l'appelant la porte dans son ticket
     * d'appariement, sans requête dans une saga.
     */
    @QueryHandler
    public List<QuestionLanguageCoverage> handle(QuestionQuery.GetTopicLanguageCoverageQuery query) {
        List<Question> approved = questions.findByTopicAndStatus(query.topicId(), QuestionStatus.APPROVED);
        List<QuestionLanguageCoverage> coverage = new ArrayList<>();
        for (Set<Language> languages : languageCombinations()) {
            int count = 0;
            for (Question question : approved) {
                if (question.contents().keySet().containsAll(languages)) {
                    count++;
                }
            }
            coverage.add(new QuestionLanguageCoverage(languages, count));
        }
        return coverage;
    }

    /** Les questions d'un sujet dans l'atelier : toutes pour un gestionnaire, les siennes pour un rédacteur. */
    @QueryHandler
    public List<EditorQuestion> handle(QuestionQuery.GetEditorQuestionsQuery query) {
        Requester viewer = query.viewer();
        TopicTeamRole role = topics.findById(query.topicId())
                .map(topic -> topic.roleOf(viewer.playerId()))
                .orElse(null);
        TopicPermissions permissions = viewer.permissions(role);
        if (!permissions.canContribute()) {
            throw new TopicProblems.TopicNotOwnerProblem(query.topicId().value(), viewer.playerId().value());
        }
        List<Question> visible = new ArrayList<>();
        for (Question question : questions.findByTopic(query.topicId())) {
            if (permissions.canManage() || viewer.playerId().equals(question.creatorId())) {
                visible.add(question);
            }
        }
        visible.sort(Comparator.comparing(Question::createdAt).reversed());
        List<QuestionIdentifier> questionIds = new ArrayList<>();
        for (Question question : visible) {
            questionIds.add(question.questionId());
        }
        Map<QuestionIdentifier, QuestionReportCount> counts = reportCounts.findAll(questionIds);
        List<EditorQuestion> result = new ArrayList<>();
        for (Question question : visible) {
            result.add(EditorQuestion.of(question, countOf(counts, question)));
        }
        return result;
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

    private static QuestionReportCount countOf(Map<QuestionIdentifier, QuestionReportCount> counts, Question question) {
        QuestionReportCount count = counts.get(question.questionId());
        if (count == null) {
            return QuestionReportCount.none(question.questionId(), question.topicId());
        }
        return count;
    }

    private static List<Set<Language>> languageCombinations() {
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
}
