package com.joutio.theme.application.projection;

import com.joutio.microservice.core.domain.model.event.EventEnvelope;
import com.joutio.theme.domain.command.TopicFollowCommand;
import com.joutio.theme.domain.event.TopicFollowEvent;
import com.joutio.theme.domain.model.TopicFollow;
import com.joutio.theme.domain.port.out.TopicFollowRepositoryPort;
import com.joutio.theme.domain.query.TopicQuery.GetTopicFollowQuery;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Read model des suivis : le record {@link TopicFollow}, écrit puis émis à {@link GetTopicFollowQuery}. */
@Component
@ProcessingGroup("theme-projection")
public class TopicFollowProjection {

    private final TopicFollowRepositoryPort follows;
    private final QueryUpdateEmitter emitter;

    public TopicFollowProjection(TopicFollowRepositoryPort follows, QueryUpdateEmitter emitter) {
        this.follows = follows;
        this.emitter = emitter;
    }

    @EventHandler
    @Transactional
    public void on(TopicFollowEvent event, @SequenceNumber long sequence, @Timestamp Instant at) {
        follows.save(TopicFollow.of(event, sequence));
        String followId = TopicFollowCommand.followId(event.userId(), event.topicId());
        emitter.emit(GetTopicFollowQuery.class, query -> query.followId().equals(followId),
                EventEnvelope.of(followId, sequence, at, event));
    }
}
