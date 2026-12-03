package com.joutio.theme.domain.event;

import java.time.Instant;

/** Ce qui attend l'équipe d'un sujet change : l'état entier après le changement, et la question qui l'a changé. */
public sealed interface TopicModerationEvent {

    String topicId();

    /**
     * @param pending   la question attend une validation
     * @param reported  la question a au moins un signalement ouvert
     * @param suspended la question est suspendue
     */
    record TopicModerationChangedEvent(
            String topicId,
            String questionId,
            boolean pending,
            boolean reported,
            boolean suspended,
            int pendingQuestions,
            int reportedQuestions,
            int suspendedQuestions,
            Instant changedAt
    ) implements TopicModerationEvent {
    }
}
