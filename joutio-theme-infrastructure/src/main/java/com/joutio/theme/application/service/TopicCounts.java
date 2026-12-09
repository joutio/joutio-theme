package com.joutio.theme.application.service;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.port.out.QuestionReportCountRepositoryPort;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.port.out.TopicFollowerRepositoryPort;
import com.joutio.theme.domain.port.out.TopicModerationRepositoryPort;
import com.joutio.theme.domain.port.out.TopicPlayedGameRepositoryPort;
import com.joutio.theme.domain.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.domain.query.TopicModeration;
import com.joutio.theme.domain.query.TopicModerationEvent.TopicModerationUpdatedEvent;
import com.joutio.theme.domain.query.TopicPopularity;
import com.joutio.theme.domain.query.TopicPopularityEvent.TopicPopularityUpdatedEvent;
import com.joutio.theme.domain.query.TopicQuery.GetTopicModerationQuery;
import com.joutio.theme.domain.query.TopicQuery.GetTopicPopularityQuery;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Les compteurs d'un sujet, recomptés depuis leurs sources (abonnés, parties, questions, signalements) : un rejeu ou
 * un fait manqué ne les fausse pas. Une ligne qui change voit sa version avancer et est émise à sa requête en
 * {@link EventEnvelope}.
 */
@Service
public class TopicCounts {

    private final TopicPopularityRepositoryPort popularities;
    private final TopicModerationRepositoryPort moderations;
    private final TopicFollowerRepositoryPort followers;
    private final TopicPlayedGameRepositoryPort games;
    private final QuestionRepositoryPort questions;
    private final QuestionReportCountRepositoryPort reportCounts;
    private final QueryUpdateEmitter emitter;

    public TopicCounts(TopicPopularityRepositoryPort popularities,
                       TopicModerationRepositoryPort moderations,
                       TopicFollowerRepositoryPort followers,
                       TopicPlayedGameRepositoryPort games,
                       QuestionRepositoryPort questions,
                       QuestionReportCountRepositoryPort reportCounts,
                       QueryUpdateEmitter emitter) {
        this.popularities = popularities;
        this.moderations = moderations;
        this.followers = followers;
        this.games = games;
        this.questions = questions;
        this.reportCounts = reportCounts;
        this.emitter = emitter;
    }

    /** Recompte la popularité ; {@code freshAt} avance à la publication et quand le nombre d'approuvées change. */
    public void refreshPopularity(TopicIdentifier topicId, Instant at, boolean published) {
        TopicPopularity current = popularities.find(topicId).orElseGet(() -> TopicPopularity.empty(topicId));
        int approved = questions.countByTopicAndStatus(topicId, QuestionStatus.APPROVED);
        Instant freshAt = current.freshAt();
        if (published || approved != current.approvedQuestions()) {
            freshAt = at;
        }
        TopicPopularity next = new TopicPopularity(
                topicId,
                followers.countByTopic(topicId),
                games.countByTopic(topicId),
                approved,
                freshAt,
                current.version());
        if (next.equals(current)) {
            return;
        }
        TopicPopularity saved = popularities.save(next);
        EventEnvelope envelope = EventEnvelope.of(
                topicId.value(),
                saved.version(),
                at,
                TopicPopularityUpdatedEvent.of(saved));
        emitter.emit(GetTopicPopularityQuery.class, query -> query.topicId().equals(topicId), envelope);
    }

    /** Recompte ce qui attend l'équipe : questions à valider, signalées, suspendues. */
    public void refreshModeration(TopicIdentifier topicId, Instant at) {
        TopicModeration current = moderations.find(topicId).orElseGet(() -> TopicModeration.empty(topicId));
        TopicModeration next = new TopicModeration(
                topicId,
                questions.countByTopicAndStatus(topicId, QuestionStatus.PENDING),
                reportCounts.countOpenByTopic(topicId),
                questions.countByTopicAndStatus(topicId, QuestionStatus.SUSPENDED),
                current.version());
        if (next.equals(current)) {
            return;
        }
        TopicModeration saved = moderations.save(next);
        EventEnvelope envelope = EventEnvelope.of(
                topicId.value(),
                saved.version(),
                at,
                TopicModerationUpdatedEvent.of(saved));
        emitter.emit(GetTopicModerationQuery.class, query -> query.topicId().equals(topicId), envelope);
    }

    /** Le sujet supprimé n'a plus de compteurs. */
    public void forget(TopicIdentifier topicId) {
        popularities.delete(topicId);
        moderations.delete(topicId);
    }

    public void reset() {
        popularities.deleteAll();
        moderations.deleteAll();
        followers.deleteAll();
        games.deleteAll();
    }
}
