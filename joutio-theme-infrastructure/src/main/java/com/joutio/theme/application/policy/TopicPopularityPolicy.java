package com.joutio.theme.application.policy;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.theme.domain.command.TopicPopularityCommand;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.event.TopicFollowEvent;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.TopicStatus;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.DisallowReplay;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

/**
 * Compte ce qui fait la popularité d'un sujet ({@code TopicPopularityAggregate}) : abonnés, parties, questions
 * approuvées, publication. Les commandes nomment leur source : l'agrégat ne compte rien deux fois.
 */
@Component
@DisallowReplay
@ProcessingGroup("theme-projection")
public class TopicPopularityPolicy {

    private final CommandGateway commands;

    public TopicPopularityPolicy(CommandGateway commands) {
        this.commands = commands;
    }

    @EventHandler
    public void on(TopicFollowEvent.TopicFollowedEvent event) {
        commands.send(TopicPopularityCommand.CountTopicFollowerCommand.of(event.topicId(), event.userId(), true,
                event.followedAt()));
    }

    @EventHandler
    public void on(TopicFollowEvent.TopicUnfollowedEvent event) {
        commands.send(TopicPopularityCommand.CountTopicFollowerCommand.of(event.topicId(), event.userId(), false,
                event.unfollowedAt()));
    }

    @EventHandler
    public void on(GameEvent.GameCreatedEvent event) {
        if (event.gameId() != null && event.topicId() != null) {
            commands.send(TopicPopularityCommand.CountTopicGameCommand.of(event.topicId(), event.gameId(),
                    event.createdAt()));
        }
    }

    @EventHandler
    public void on(QuestionEvent.QuestionStatusChangedEvent event) {
        boolean approved = event.status() == QuestionStatus.APPROVED;
        if (approved != (event.previousStatus() == QuestionStatus.APPROVED)) {
            commands.send(TopicPopularityCommand.CountApprovedQuestionCommand.of(event.topicId(), event.questionId(),
                    approved, event.changedAt()));
        }
    }

    @EventHandler
    public void on(QuestionEvent.QuestionDeletedEvent event) {
        commands.send(TopicPopularityCommand.CountApprovedQuestionCommand.of(event.topicId(), event.questionId(),
                false, event.deletedAt()));
    }

    @EventHandler
    public void on(TopicEvent.TopicStatusChangedEvent event) {
        if (event.status() == TopicStatus.PUBLISHED) {
            commands.send(TopicPopularityCommand.MarkTopicPublishedCommand.of(event.topicId(), event.changedAt()));
        }
    }
}
