package com.joutio.theme.domain.aggregate;

import com.joutio.theme.domain.command.TopicFollowCommand;
import com.joutio.theme.domain.event.TopicFollowEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateCreationPolicy;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.modelling.command.CreationPolicy;
import org.axonframework.spring.stereotype.Aggregate;

import java.time.Instant;

/**
 * Le suivi d'un sujet par un joueur, identifié par {@code userId:topicId}. Non destructif : ne plus suivre repasse
 * {@code followed} à faux, si bien que suivre, ne plus suivre et suivre à nouveau sont idempotents et sans course
 * (Axon sérialise les commandes d'un même agrégat). L'existence du sujet n'est pas vérifiée : un sujet inconnu n'a pas
 * de carte et reste invisible.
 */
@Aggregate
public class TopicFollowAggregate {

    @AggregateIdentifier
    private String followId;
    private boolean followed;

    protected TopicFollowAggregate() {
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(TopicFollowCommand.FollowTopicCommand command) {
        if (!followed) {
            AggregateLifecycle.apply(new TopicFollowEvent.TopicFollowedEvent(command.topicId(), command.userId(),
                    Instant.now()));
        }
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(TopicFollowCommand.UnfollowTopicCommand command) {
        if (followed) {
            AggregateLifecycle.apply(new TopicFollowEvent.TopicUnfollowedEvent(command.topicId(), command.userId(),
                    Instant.now()));
        }
    }

    @EventSourcingHandler
    void on(TopicFollowEvent.TopicFollowedEvent event) {
        this.followId = TopicFollowCommand.followId(event.userId(), event.topicId());
        this.followed = true;
    }

    @EventSourcingHandler
    void on(TopicFollowEvent.TopicUnfollowedEvent event) {
        this.followed = false;
    }
}
