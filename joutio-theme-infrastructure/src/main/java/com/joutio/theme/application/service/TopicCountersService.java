package com.joutio.theme.application.service;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.QuestionReportSort;
import com.joutio.theme.domain.model.QuestionReportStatus;
import com.joutio.theme.domain.model.QuestionReportSummaryFilter;
import com.joutio.theme.domain.model.QuestionReportsEventResponse;
import com.joutio.theme.domain.model.QuestionReportsResponse;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.ReportedQuestionResponse;
import com.joutio.theme.domain.model.TopicStatsResponse;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.model.TopicQueueResponse;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.ListVersionPort;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import com.joutio.theme.domain.query.QuestionReportQuery.GetQuestionReportsQuery;
import com.joutio.theme.domain.query.TopicQuery.GetTopicQueueQuery;
import com.joutio.theme.domain.query.TopicQuery.GetTopicStatsQuery;
import org.axonframework.messaging.unitofwork.CurrentUnitOfWork;
import org.axonframework.messaging.unitofwork.UnitOfWork;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Les ressources calculées d'un sujet : ses compteurs ({@link GetTopicStatsQuery}), sa file ({@link GetTopicQueueQuery})
 * et sa file des signalements ({@link GetQuestionReportsQuery}, une entrée par question signalée). Lecture, et émission
 * de chaque changement : valeur entière pour les compteurs et la file, entrée ou sortie pour les signalements.
 *
 * <p>Elles sont calculées depuis plusieurs read models, écrits par différents handlers du même événement. Les
 * projections ne font donc que signaler un changement ; le calcul et l'émission ont lieu à la préparation du commit de
 * l'unité de travail, une fois par sujet et par question, quand tous les handlers ont écrit.</p>
 */
@Service
public class TopicCountersService {

    static final String TOPIC_QUEUE = "topic-queue";
    static final String QUESTION_REPORTS = "question-reports";
    static final String TOPIC_STATS = "topic-stats";
    private static final String CHANGES = TopicCountersService.class.getName() + ".changes";

    private final QuestionRepositoryPort questions;
    private final QuestionReportRepositoryPort reports;
    private final TopicTeamRepositoryPort teams;
    private final TopicRepositoryPort topics;
    private final ListVersionPort versions;
    private final QueryUpdateEmitter emitter;

    public TopicCountersService(QuestionRepositoryPort questions, QuestionReportRepositoryPort reports,
                             TopicTeamRepositoryPort teams, TopicRepositoryPort topics, ListVersionPort versions,
                             QueryUpdateEmitter emitter) {
        this.questions = questions;
        this.reports = reports;
        this.teams = teams;
        this.topics = topics;
        this.versions = versions;
        this.emitter = emitter;
    }

    /** Les compteurs du sujet, {@code null} s'il n'existe pas. */
    public @Nullable TopicStatsResponse stats(String topicId) {
        return stats(topicId, versions.current(TOPIC_STATS, topicId));
    }

    public TopicQueueResponse queue(String topicId) {
        return queue(topicId, versions.current(TOPIC_QUEUE, topicId));
    }

    /** La file des signalements, pour le créateur ou un administrateur du sujet seulement. */
    public QuestionReportsResponse questionReports(String viewerId, String topicId) {
        TopicTeamRole role = teams.members(topicId).get(viewerId);
        if (role != TopicTeamRole.CREATOR && role != TopicTeamRole.ADMIN) {
            throw new TopicProblems.TopicNotOwnerProblem(topicId, viewerId);
        }
        long version = versions.current(QUESTION_REPORTS, topicId);
        return new QuestionReportsResponse(topicId, reports.findSummaryPage(openIn(topicId),
                        QuestionReportSort.RECENT_REPORT, 0, QuestionReportsResponse.LIMIT).content().stream()
                .map(summary -> entry(summary.questionId()))
                .filter(Objects::nonNull)
                .toList(), version);
    }

    /** Abonnés, questions jouables ou parties ont peut-être changé. */
    public void statsChanged(String topicId, Instant at) {
        record(at, changes -> changes.stats.add(topicId));
    }

    /** Les compteurs de la file ont peut-être changé (question créée, validée, suspendue…). */
    public void queueChanged(String topicId, Instant at) {
        record(at, changes -> changes.topics.add(topicId));
    }

    /** L'entrée de la question dans la file des signalements a peut-être changé ; les compteurs aussi. */
    public void questionChanged(String topicId, String questionId, Instant at) {
        record(at, changes -> {
            changes.topics.add(topicId);
            changes.questions.put(questionId, topicId);
        });
    }

    /** Enregistre le changement dans l'unité de travail, appliqué à la préparation du commit ; hors unité, aussitôt. */
    private void record(Instant at, Consumer<Changes> change) {
        if (!CurrentUnitOfWork.isStarted()) {
            Changes changes = new Changes(at);
            change.accept(changes);
            flush(changes);
            return;
        }
        UnitOfWork<?> unitOfWork = CurrentUnitOfWork.get().root();
        change.accept(unitOfWork.getOrComputeResource(CHANGES, _ -> {
            Changes changes = new Changes(at);
            unitOfWork.onPrepareCommit(_ -> flush(changes));
            return changes;
        }));
    }

    private void flush(Changes changes) {
        changes.questions.forEach((questionId, topicId) -> {
            ReportedQuestionResponse entry = entry(questionId);
            emitReports(topicId, changes.at, entry == null
                    ? new QuestionReportsEventResponse.Removed(questionId)
                    : new QuestionReportsEventResponse.Upserted(entry));
        });
        changes.topics.forEach(topicId -> {
            TopicQueueResponse queue = queue(topicId, versions.increment(TOPIC_QUEUE, topicId));
            emitter.emit(GetTopicQueueQuery.class, query -> query.topicId().equals(topicId), queue);
        });
        changes.stats.forEach(topicId -> {
            TopicStatsResponse stats = stats(topicId, versions.increment(TOPIC_STATS, topicId));
            if (stats != null) {
                emitter.emit(GetTopicStatsQuery.class, query -> query.topicId().equals(topicId), stats);
            }
        });
        changes.questions.clear();
        changes.topics.clear();
        changes.stats.clear();
    }

    private void emitReports(String topicId, Instant at, QuestionReportsEventResponse event) {
        long version = versions.increment(QUESTION_REPORTS, topicId);
        emitter.emit(GetQuestionReportsQuery.class, query -> query.topicId().equals(topicId),
                EventEnvelope.of(topicId, version, at, event));
    }

    private @Nullable ReportedQuestionResponse entry(String questionId) {
        return questions.findById(questionId)
                .map(question -> ReportedQuestionResponse.of(question, reports.findByQuestionId(questionId)))
                .orElse(null);
    }

    private TopicQueueResponse queue(String topicId, long version) {
        return new TopicQueueResponse(topicId,
                questions.countByTopicIdAndStatus(topicId, QuestionStatus.PENDING),
                (int) reports.findSummaryPage(openIn(topicId), QuestionReportSort.RECENT_REPORT, 0, 1).totalElements(),
                questions.countByTopicIdAndStatus(topicId, QuestionStatus.SUSPENDED),
                version);
    }

    private @Nullable TopicStatsResponse stats(String topicId, long version) {
        return topics.findById(topicId)
                .map(topic -> new TopicStatsResponse(topicId,
                        topic.followersCounter() == null ? 0 : topic.followersCounter(),
                        topic.questionsCounter() == null ? 0
                                : topic.questionsCounter().getOrDefault(QuestionStatus.APPROVED, 0),
                        topic.gamesCounter() == null ? 0 : topic.gamesCounter(),
                        version))
                .orElse(null);
    }

    private static QuestionReportSummaryFilter openIn(String topicId) {
        return new QuestionReportSummaryFilter(QuestionReportStatus.OPEN, topicId, null);
    }

    private static class Changes {
        final Instant at;
        final Set<String> topics = new LinkedHashSet<>();
        final Set<String> stats = new LinkedHashSet<>();
        final Map<String, String> questions = new LinkedHashMap<>();

        Changes(Instant at) {
            this.at = at;
        }
    }
}
