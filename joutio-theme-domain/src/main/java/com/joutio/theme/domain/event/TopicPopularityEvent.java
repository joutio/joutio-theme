package com.joutio.theme.domain.event;

import org.jspecify.annotations.Nullable;

import java.time.Instant;

/** La popularité d'un sujet change : l'état entier après le changement, et sa source. */
public sealed interface TopicPopularityEvent {

    String topicId();

    /** Ce qui a changé la popularité. */
    enum Source { FOLLOWER, GAME, APPROVED_QUESTION, PUBLICATION }

    /**
     * @param source   ce qui a changé
     * @param sourceId abonné, partie ou question concerné ; le sujet pour une publication
     * @param counted  la source compte désormais (abonné, partie, question approuvée), ou plus
     * @param freshAt  dernière publication ou dernier changement du nombre de questions approuvées
     */
    record TopicPopularityChangedEvent(
            String topicId,
            Source source,
            String sourceId,
            boolean counted,
            int followers,
            int games,
            int approvedQuestions,
            @Nullable Instant freshAt,
            Instant changedAt
    ) implements TopicPopularityEvent {
    }
}
