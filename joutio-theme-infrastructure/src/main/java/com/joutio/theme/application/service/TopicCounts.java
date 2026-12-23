package com.joutio.theme.application.service;

import com.joutio.theme.application.port.out.QuestionReportCountRepositoryPort;
import com.joutio.theme.application.port.out.QuestionRepositoryPort;
import com.joutio.theme.application.port.out.TopicFollowerRepositoryPort;
import com.joutio.theme.application.port.out.TopicModerationRepositoryPort;
import com.joutio.theme.application.port.out.TopicPlayedGameRepositoryPort;
import com.joutio.theme.application.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.query.TopicModeration;
import com.joutio.theme.domain.query.TopicPopularity;
import org.jmolecules.ddd.annotation.Service;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Les compteurs d'un sujet, recomptés depuis leurs sources (abonnés, parties, questions, signalements) : un rejeu ou
 * un fait manqué ne les fausse pas. Une ligne qui change voit sa version avancer.
 */
@Service
@Component
public class TopicCounts {

    private final TopicPopularityRepositoryPort popularities;
    private final TopicModerationRepositoryPort moderations;
    private final TopicFollowerRepositoryPort followers;
    private final TopicPlayedGameRepositoryPort games;
    private final QuestionRepositoryPort questions;
    private final QuestionReportCountRepositoryPort reportCounts;

    public TopicCounts(TopicPopularityRepositoryPort popularities,
                       TopicModerationRepositoryPort moderations,
                       TopicFollowerRepositoryPort followers,
                       TopicPlayedGameRepositoryPort games,
                       QuestionRepositoryPort questions,
                       QuestionReportCountRepositoryPort reportCounts) {
        this.popularities = popularities;
        this.moderations = moderations;
        this.followers = followers;
        this.games = games;
        this.questions = questions;
        this.reportCounts = reportCounts;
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
        popularities.save(next);
    }

    /** Recompte ce qui attend l'équipe : questions à valider, signalées, suspendues. */
    public void refreshModeration(TopicIdentifier topicId) {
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
    }

    /** Le sujet supprimé n'a plus de compteurs. */
    public void forget(TopicIdentifier topicId) {
        popularities.delete(topicId);
        moderations.delete(topicId);
    }
}
