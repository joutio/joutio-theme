package com.joutio.theme.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.event.TopicModerationEvent;
import com.joutio.theme.domain.model.TopicModeration;
import com.joutio.theme.domain.port.out.TopicModerationRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery.GetTopicModerationQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Read model de la modération : le record {@link TopicModeration}, écrit puis émis à {@link GetTopicModerationQuery}. */
@Component
@ProcessingGroup("theme-projection")
public class TopicModerationProjection {

    private final TopicModerationRepositoryPort moderations;
    private final QueryUpdateEmitter emitter;

    public TopicModerationProjection(TopicModerationRepositoryPort moderations, QueryUpdateEmitter emitter) {
        this.moderations = moderations;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(TopicModerationEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        moderations.save(TopicModeration.of(event, sequence));
        emitter.emit(GetTopicModerationQuery.class, query -> query.topicId().equals(event.topicId()),
                EventEnvelope.of(event.topicId(), sequence, at, event));
    }
}
