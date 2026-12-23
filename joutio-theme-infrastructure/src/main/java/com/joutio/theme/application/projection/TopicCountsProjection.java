package com.joutio.theme.application.projection;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.player.domain.event.PlayerTopicFollowEvent;
import com.joutio.theme.application.port.out.TopicFollowerRepositoryPort;
import com.joutio.theme.application.port.out.TopicPlayedGameRepositoryPort;
import com.joutio.theme.application.service.TopicCounts;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.event.QuestionReportEvent;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.Timestamp;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * La popularité et la modération des sujets ({@link TopicCounts}). Passe après les read models du groupe
 * ({@code @Order(10)}) : les questions et les signalements comptés sont déjà à jour. Les abonnés viennent des suivis
 * du joueur, les parties de leur création ({@code joutio-game}, bots compris).
 */
@Component
@Order(10)
@ProcessingGroup("theme-projection")
public class TopicCountsProjection {

    private final TopicCounts counts;
    private final TopicFollowerRepositoryPort followers;
    private final TopicPlayedGameRepositoryPort games;

    public TopicCountsProjection(TopicCounts counts,
                                 TopicFollowerRepositoryPort followers,
                                 TopicPlayedGameRepositoryPort games) {
        this.counts = counts;
        this.followers = followers;
        this.games = games;
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicPublishedEvent event) {
        counts.refreshPopularity(event.topicId(), event.publishedAt(), true);
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicDeletedEvent event) {
        counts.forget(event.topicId());
    }

    @EventHandler
    @Transactional
    public void on(QuestionEvent event, @Timestamp Instant at) {
        counts.refreshPopularity(event.topicId(), at, false);
        counts.refreshModeration(event.topicId());
    }

    @EventHandler
    @Transactional
    public void on(QuestionReportEvent event, @Timestamp Instant at) {
        counts.refreshModeration(event.topicId());
    }

    @EventHandler
    @Transactional
    public void on(PlayerTopicFollowEvent.TopicFollowedEvent event) {
        TopicIdentifier topicId = new TopicIdentifier(event.topicId().value());
        followers.add(topicId, new PlayerIdentifier(event.playerId().value()));
        counts.refreshPopularity(topicId, event.followedAt(), false);
    }

    @EventHandler
    @Transactional
    public void on(PlayerTopicFollowEvent.TopicUnfollowedEvent event) {
        TopicIdentifier topicId = new TopicIdentifier(event.topicId().value());
        followers.remove(topicId, new PlayerIdentifier(event.playerId().value()));
        counts.refreshPopularity(topicId, event.unfollowedAt(), false);
    }

    @EventHandler
    @Transactional
    public void on(GameEvent.GameCreatedEvent event) {
        TopicIdentifier topicId = new TopicIdentifier(event.topicId().value());
        games.record(new GameIdentifier(event.gameId().value()), topicId, event.createdAt());
        counts.refreshPopularity(topicId, event.createdAt(), false);
    }
}
