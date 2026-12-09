package com.joutio.theme.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.domain.query.TopicQuery.GetTopicQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Read model du sujet ({@code topic}), construit depuis ses faits puis émis à {@link GetTopicQuery}. */
@Component
@Order(0)
@ProcessingGroup("theme-projection")
public class TopicProjection {

    private final TopicRepositoryPort topics;
    private final QueryUpdateEmitter emitter;

    public TopicProjection(TopicRepositoryPort topics, QueryUpdateEmitter emitter) {
        this.topics = topics;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicCreatedEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        topics.save(Topic.created(event, sequence));
        emit(event, sequence, at);
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicDeletedEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        topics.delete(event.topicId());
        emit(event, sequence, at);
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        Topic topic = topics.findById(event.topicId()).orElseThrow();
        topics.save(topic.apply(event, sequence));
        emit(event, sequence, at);
    }

    private void emit(TopicEvent event, long sequence, Instant at) {
        EventEnvelope envelope = EventEnvelope.of(event.topicId().value(), sequence, at, event);
        emitter.emit(GetTopicQuery.class, query -> query.topicId().equals(event.topicId()), envelope);
    }
}
