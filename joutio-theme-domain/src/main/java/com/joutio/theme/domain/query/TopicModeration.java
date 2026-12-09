package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.jmolecules.architecture.cqrs.QueryModel;

/**
 * Ce qui attend l'équipe d'un sujet, lu dans l'atelier : read model sans agrégat tenu par
 * {@code TopicModerationProjection}.
 *
 * @param pendingQuestions   questions à valider
 * @param reportedQuestions  questions avec au moins un signalement ouvert
 * @param suspendedQuestions questions suspendues
 * @param version            version de la ligne, -1 avant le premier fait compté
 */
@QueryModel
public record TopicModeration(TopicIdentifier topicId, int pendingQuestions, int reportedQuestions,
                              int suspendedQuestions, long version) {

    /** Un sujet dont rien n'est encore compté. */
    public static TopicModeration empty(TopicIdentifier topicId) {
        return new TopicModeration(topicId, 0, 0, 0, -1);
    }
}
