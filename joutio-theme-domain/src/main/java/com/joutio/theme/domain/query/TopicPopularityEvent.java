package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Événements de lecture de la popularité (ressource {@code topic-popularity}), émis par sa projection en
 * {@code EventEnvelope}, à la version de la ligne.
 */
public sealed interface TopicPopularityEvent {

    TopicIdentifier topicId();

    /** Les compteurs après le changement. */
    record TopicPopularityUpdatedEvent(TopicIdentifier topicId, int followers, int games, int approvedQuestions,
                                       @Nullable Instant freshAt) implements TopicPopularityEvent {

        public static TopicPopularityUpdatedEvent of(TopicPopularity popularity) {
            return new TopicPopularityUpdatedEvent(
                    popularity.topicId(),
                    popularity.followers(),
                    popularity.games(),
                    popularity.approvedQuestions(),
                    popularity.freshAt());
        }
    }
}
