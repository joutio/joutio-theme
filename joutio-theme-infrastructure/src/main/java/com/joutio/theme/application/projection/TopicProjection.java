package com.joutio.theme.application.projection;

import com.joutio.theme.application.port.out.TopicRepositoryPort;
import com.joutio.theme.application.service.WorkshopChanges;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.query.Topic;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.SequenceNumber;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

/**
 * Read model du sujet ({@code topic}), construit depuis ses faits ; chaque changement prévient les membres de son
 * atelier ({@link WorkshopChanges}).
 */
@Component
@Order(0)
@ProcessingGroup("theme-projection")
public class TopicProjection {

    private final TopicRepositoryPort topics;
    private final WorkshopChanges workshops;

    public TopicProjection(TopicRepositoryPort topics, WorkshopChanges workshops) {
        this.topics = topics;
        this.workshops = workshops;
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicCreatedEvent event, @SequenceNumber long sequence) {
        Topic topic = Topic.created(event, sequence);
        topics.save(topic);
        workshops.notify(topic.topicId(), WorkshopChanges.membersOf(topic));
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent.TopicDeletedEvent event) {
        topics.findById(event.topicId())
                .ifPresent(topic -> workshops.notify(topic.topicId(), WorkshopChanges.membersOf(topic)));
        topics.delete(event.topicId());
    }

    @EventHandler
    @Transactional
    public void on(TopicEvent event, @SequenceNumber long sequence) {
        Topic before = topics.findById(event.topicId()).orElseThrow();
        Topic after = before.apply(event, sequence);
        topics.save(after);
        Set<PlayerIdentifier> members = new HashSet<>(WorkshopChanges.membersOf(before));
        members.addAll(WorkshopChanges.membersOf(after));
        workshops.notify(after.topicId(), members);
    }
}
