package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.TopicIdentifier;

/**
 * Événements de lecture de la modération d'un sujet (ressource {@code topic-moderation}), émis par sa projection en
 * {@code EventEnvelope}, à la version de la ligne.
 */
public sealed interface TopicModerationEvent {

    TopicIdentifier topicId();

    /** Les compteurs après le changement. */
    record TopicModerationUpdatedEvent(TopicIdentifier topicId, int pendingQuestions, int reportedQuestions,
                                       int suspendedQuestions) implements TopicModerationEvent {

        public static TopicModerationUpdatedEvent of(TopicModeration moderation) {
            return new TopicModerationUpdatedEvent(
                    moderation.topicId(),
                    moderation.pendingQuestions(),
                    moderation.reportedQuestions(),
                    moderation.suspendedQuestions());
        }
    }
}
