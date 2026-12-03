package com.joutio.theme.application.projection;

import com.joutio.game.domain.event.GameEvent;
import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.exception.TopicProblems;
import com.joutio.theme.domain.model.Topic;
import com.joutio.theme.domain.port.out.TopicPlayedGameRefRepositoryPort;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery.GetTopicQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Read model des sujets : le record {@link Topic} (ligne {@code topic_entry} et équipe {@code topic_team_member}),
 * écrit à chaque événement de {@code TopicAggregate} puis émis à {@link GetTopicQuery} en {@link EventEnvelope}. Elle
 * tient aussi les parties connues de chaque sujet, pour le tri « En ce moment ».
 */
@Component
@ProcessingGroup("theme-projection")
public class TopicProjection {

    private final TopicRepositoryPort topics;
    private final TopicPlayedGameRefRepositoryPort games;
    private final QueryUpdateEmitter emitter;

    public TopicProjection(TopicRepositoryPort topics, TopicPlayedGameRefRepositoryPort games,
                           QueryUpdateEmitter emitter) {
        this.topics = topics;
        this.games = games;
        this.emitter = emitter;
    }

    /** Un sujet supprimé disparaît ; ses questions, sa popularité et ses suivis restent sans effet. */
    @EventHandler
    @Transactional
    public void on(TopicEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        if (event instanceof TopicEvent.TopicDeletedEvent) {
            topics.deleteById(event.topicId());
        } else if (event instanceof TopicEvent.TopicCreatedEvent created) {
            topics.save(Topic.created(created, sequence));
        } else if (!(event instanceof TopicEvent.TopicUnpublishedAfterAccountDeletionEvent)) {
            topics.save(topics.findById(event.topicId())
                    .orElseThrow(() -> new TopicProblems.TopicNotFoundProblem(event.topicId()))
                    .apply(event, sequence));
        }
        emitter.emit(GetTopicQuery.class, query -> query.topicId().equals(event.topicId()),
                EventEnvelope.of(event.topicId(), sequence, at, event));
    }

    /** Les parties de chaque sujet, datées : le tri « En ce moment » ({@code TRENDING}). */
    @EventHandler
    @Transactional
    public void on(GameEvent.GameCreatedEvent event) {
        if (event.gameId() != null && event.topicId() != null) {
            games.record(event.gameId(), event.topicId(), event.createdAt());
        }
    }
}
