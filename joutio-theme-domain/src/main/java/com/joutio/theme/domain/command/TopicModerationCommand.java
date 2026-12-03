package com.joutio.theme.domain.command;

import com.joutio.theme.domain.model.QuestionStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * Ce qui attend l'équipe d'un sujet ({@code TopicModerationAggregate}) : questions à valider, signalées, suspendues.
 * Chaque commande décrit l'état d'une question : la rejouer ne change rien.
 */
public sealed interface TopicModerationCommand {

    String moderationId();

    static String moderationId(String topicId) {
        return "moderation:" + topicId;
    }

    /** La question change de statut ; {@code status} est {@code null} quand elle est supprimée. */
    record RecordQuestionStatusCommand(@TargetAggregateIdentifier String moderationId, String topicId,
                                       String questionId, @Nullable QuestionStatus status, Instant at)
            implements TopicModerationCommand {

        public static RecordQuestionStatusCommand of(String topicId, String questionId,
                                                     @Nullable QuestionStatus status, Instant at) {
            return new RecordQuestionStatusCommand(TopicModerationCommand.moderationId(topicId), topicId, questionId, status, at);
        }
    }

    /** La question a au moins un signalement ouvert ({@code reported}), ou plus aucun. */
    record RecordQuestionReportsCommand(@TargetAggregateIdentifier String moderationId, String topicId,
                                        String questionId, boolean reported, Instant at)
            implements TopicModerationCommand {

        public static RecordQuestionReportsCommand of(String topicId, String questionId, boolean reported,
                                                      Instant at) {
            return new RecordQuestionReportsCommand(TopicModerationCommand.moderationId(topicId), topicId, questionId, reported, at);
        }
    }
}
