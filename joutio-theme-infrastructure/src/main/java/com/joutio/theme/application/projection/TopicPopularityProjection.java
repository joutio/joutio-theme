package com.joutio.theme.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.event.TopicPopularityEvent;
import com.joutio.theme.domain.model.TopicPopularity;
import com.joutio.theme.domain.port.out.TopicPopularityRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery.GetTopicPopularityQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Read model de la popularité : le record {@link TopicPopularity}, écrit puis émis à {@link GetTopicPopularityQuery}. */
@Component
@ProcessingGroup("theme-projection")
public class TopicPopularityProjection {

    private final TopicPopularityRepositoryPort popularities;
    private final QueryUpdateEmitter emitter;

    public TopicPopularityProjection(TopicPopularityRepositoryPort popularities, QueryUpdateEmitter emitter) {
        this.popularities = popularities;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(TopicPopularityEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        popularities.save(TopicPopularity.of(event, sequence));
        emitter.emit(GetTopicPopularityQuery.class, query -> query.topicId().equals(event.topicId()),
                EventEnvelope.of(event.topicId(), sequence, at, event));
    }
}
