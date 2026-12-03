package com.joutio.theme.domain.model;

import com.joutio.theme.domain.event.TopicModerationEvent;

/**
 * Ce qui attend l'équipe d'un sujet ({@code TopicModerationAggregate}), lu dans l'atelier.
 *
 * @param pendingQuestions   questions à valider
 * @param reportedQuestions  questions avec au moins un signalement ouvert
 * @param suspendedQuestions questions suspendues
 * @param version            séquence du dernier événement appliqué
 */
public record TopicModeration(String topicId, int pendingQuestions, int reportedQuestions, int suspendedQuestions,
                              long version) {

    /** La modération après {@code event}, de séquence {@code version}. */
    public static TopicModeration of(TopicModerationEvent event, long version) {
        return switch (event) {
            case TopicModerationEvent.TopicModerationChangedEvent changed -> new TopicModeration(changed.topicId(),
                    changed.pendingQuestions(), changed.reportedQuestions(), changed.suspendedQuestions(), version);
        };
    }
}
