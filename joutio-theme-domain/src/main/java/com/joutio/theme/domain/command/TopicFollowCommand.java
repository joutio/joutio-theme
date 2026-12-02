package com.joutio.theme.domain.command;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/**
 * Suivre un sujet ou ne plus le suivre. Le suivi est identifié par {@code userId:topicId} ({@link #followId}) : le BFF
 * pose le joueur authentifié, aucun autre ne peut viser ce suivi.
 */
public interface TopicFollowCommand {

    static String followId(String userId, String topicId) {
        return userId + ":" + topicId;
    }

    record FollowTopicCommand(@TargetAggregateIdentifier String followId, String topicId, String userId)
            implements TopicFollowCommand {

        public static FollowTopicCommand of(String topicId, String userId) {
            return new FollowTopicCommand(TopicFollowCommand.followId(userId, topicId), topicId, userId);
        }
    }

    record UnfollowTopicCommand(@TargetAggregateIdentifier String followId, String topicId, String userId)
            implements TopicFollowCommand {

        public static UnfollowTopicCommand of(String topicId, String userId) {
            return new UnfollowTopicCommand(TopicFollowCommand.followId(userId, topicId), topicId, userId);
        }
    }
}
