package com.joutio.theme.application.projection;

import com.joutio.theme.application.port.out.TopicSeedPolicyPort;
import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.event.TopicEvent;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

/**
 * Le verrou du seed : une décision éditoriale (dépublication, fermeture, suppression, archivage ou suspension d'une
 * question) arrête la complétion automatique du sujet.
 */
@Component
@ProcessingGroup("theme-projection")
public class TopicSeedPolicyProjection {

    private final TopicSeedPolicyPort policy;

    public TopicSeedPolicyProjection(TopicSeedPolicyPort policy) {
        this.policy = policy;
    }

    @EventHandler
    public void on(TopicEvent.TopicUnpublishedEvent event) {
        policy.lock(event.topicId());
    }

    @EventHandler
    public void on(TopicEvent.TopicClosedEvent event) {
        policy.lock(event.topicId());
    }

    @EventHandler
    public void on(QuestionEvent.QuestionDeletedEvent event) {
        policy.lock(event.topicId());
    }

    @EventHandler
    public void on(QuestionEvent.QuestionArchivedEvent event) {
        policy.lock(event.topicId());
    }

    @EventHandler
    public void on(QuestionEvent.QuestionSuspendedEvent event) {
        policy.lock(event.topicId());
    }
}
