package com.joutio.theme.domain.aggregate;

import com.joutio.theme.domain.command.TopicPopularityCommand;
import com.joutio.theme.domain.event.TopicPopularityEvent;
import com.joutio.theme.domain.event.TopicPopularityEvent.Source;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateCreationPolicy;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.modelling.command.CreationPolicy;
import org.axonframework.spring.stereotype.Aggregate;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * La popularité d'un sujet, identifiée par {@code popularity:topicId} : abonnés, parties, questions approuvées et
 * fraîcheur. Elle garde les abonnés, parties et questions comptés, si bien qu'une commande rejouée ne compte rien deux
 * fois. Séparée de {@code TopicAggregate} pour que l'historique du sujet ne grossisse pas d'un événement par partie.
 * Un sujet inconnu peut avoir une popularité (une partie consommée avant son sujet) : elle reste sans effet.
 */
@Aggregate
public class TopicPopularityAggregate {

    @AggregateIdentifier
    private String popularityId;
    private final Set<String> followers = new HashSet<>();
    private final Set<String> games = new HashSet<>();
    private final Set<String> approvedQuestions = new HashSet<>();
    private @Nullable Instant freshAt;

    protected TopicPopularityAggregate() {
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(TopicPopularityCommand.CountTopicFollowerCommand command) {
        if (command.following() != followers.contains(command.userId())) {
            change(command.topicId(), Source.FOLLOWER, command.userId(), command.following(), freshAt, command.at());
        }
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(TopicPopularityCommand.CountTopicGameCommand command) {
        if (!games.contains(command.gameId())) {
            change(command.topicId(), Source.GAME, command.gameId(), true, freshAt, command.at());
        }
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(TopicPopularityCommand.CountApprovedQuestionCommand command) {
        if (command.approved() != approvedQuestions.contains(command.questionId())) {
            change(command.topicId(), Source.APPROVED_QUESTION, command.questionId(), command.approved(),
                    later(command.at()), command.at());
        }
    }

    @CommandHandler
    @CreationPolicy(AggregateCreationPolicy.CREATE_IF_MISSING)
    public void handle(TopicPopularityCommand.MarkTopicPublishedCommand command) {
        Instant next = later(command.at());
        if (!next.equals(freshAt)) {
            change(command.topicId(), Source.PUBLICATION, command.topicId(), true, next, command.at());
        }
    }

    @EventSourcingHandler
    void on(TopicPopularityEvent.TopicPopularityChangedEvent event) {
        this.popularityId = TopicPopularityCommand.popularityId(event.topicId());
        Set<String> sources = switch (event.source()) {
            case FOLLOWER -> followers;
            case GAME -> games;
            case APPROVED_QUESTION -> approvedQuestions;
            case PUBLICATION -> null;
        };
        if (sources != null && event.counted()) {
            sources.add(event.sourceId());
        } else if (sources != null) {
            sources.remove(event.sourceId());
        }
        this.freshAt = event.freshAt();
    }

    private void change(String topicId, Source source, String sourceId, boolean counted, @Nullable Instant fresh,
                        Instant at) {
        int delta = counted ? 1 : -1;
        AggregateLifecycle.apply(new TopicPopularityEvent.TopicPopularityChangedEvent(topicId, source, sourceId,
                counted,
                followers.size() + (source == Source.FOLLOWER ? delta : 0),
                games.size() + (source == Source.GAME ? delta : 0),
                approvedQuestions.size() + (source == Source.APPROVED_QUESTION ? delta : 0),
                fresh, at));
    }

    private Instant later(Instant at) {
        return freshAt == null || at.isAfter(freshAt) ? at : freshAt;
    }
}
