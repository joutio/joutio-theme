package com.joutio.theme.application.projection;

import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.port.out.TopicRepositoryPort;
import com.joutio.theme.domain.query.Topic;
import com.joutio.theme.domain.query.TopicQuery.GetTopicQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


/** Read model du sujet ({@code topic}), construit depuis ses faits puis poussé entier à {@link GetTopicQuery} ; sa suppression termine la requête. */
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
    public void on(TopicEvent.TopicCreatedEvent event, @SequenceNumber long sequence) {
        save(Topic.created(event, sequence));
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicDeletedEvent event) {
        topics.delete(event.topicId());
        emitter.complete(GetTopicQuery.class, query -> query.topicId().equals(event.topicId()));
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent event, @SequenceNumber long sequence) {
        Topic topic = topics.findById(event.topicId()).orElseThrow();
        save(topic.apply(event, sequence));
    }

    private void save(Topic topic) {
        topics.save(topic);
        emitter.emit(GetTopicQuery.class, query -> query.topicId().equals(topic.topicId()), topic);
    }
}
