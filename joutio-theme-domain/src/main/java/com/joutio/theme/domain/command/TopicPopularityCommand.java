package com.joutio.theme.domain.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.Instant;

/**
 * Ce qui fait la popularité d'un sujet ({@code TopicPopularityAggregate}) : ses abonnés, ses parties, ses questions
 * approuvées, sa publication. Chaque commande nomme sa source : la rejouer ne compte rien deux fois.
 */
public sealed interface TopicPopularityCommand {

    String popularityId();

    static String popularityId(String topicId) {
        return "popularity:" + topicId;
    }

    /** Un joueur suit le sujet ({@code following}), ou ne le suit plus. */
    record CountTopicFollowerCommand(@TargetAggregateIdentifier String popularityId, String topicId, String userId,
                                     boolean following, Instant at) implements TopicPopularityCommand {

        public static CountTopicFollowerCommand of(String topicId, String userId, boolean following, Instant at) {
            return new CountTopicFollowerCommand(TopicPopularityCommand.popularityId(topicId), topicId, userId, following, at);
        }
    }

    /** Une partie est créée sur le sujet, bots compris. */
    record CountTopicGameCommand(@TargetAggregateIdentifier String popularityId, String topicId, String gameId,
                                 Instant at) implements TopicPopularityCommand {

        public static CountTopicGameCommand of(String topicId, String gameId, Instant at) {
            return new CountTopicGameCommand(TopicPopularityCommand.popularityId(topicId), topicId, gameId, at);
        }
    }

    /** Une question du sujet est approuvée ({@code approved}), ou ne l'est plus (suspendue, archivée, supprimée…). */
    record CountApprovedQuestionCommand(@TargetAggregateIdentifier String popularityId, String topicId,
                                        String questionId, boolean approved, Instant at)
            implements TopicPopularityCommand {

        public static CountApprovedQuestionCommand of(String topicId, String questionId, boolean approved,
                                                      Instant at) {
            return new CountApprovedQuestionCommand(TopicPopularityCommand.popularityId(topicId), topicId, questionId, approved, at);
        }
    }

    /** Le sujet est publié : il remonte dans « Fraîchement mis à jour ». */
    record MarkTopicPublishedCommand(@TargetAggregateIdentifier String popularityId, String topicId, Instant at)
            implements TopicPopularityCommand {

        public static MarkTopicPublishedCommand of(String topicId, Instant at) {
            return new MarkTopicPublishedCommand(TopicPopularityCommand.popularityId(topicId), topicId, at);
        }
    }
}
