package com.joutio.theme.application.projection;

import com.joutio.theme.domain.event.QuestionEvent;
import com.joutio.theme.domain.event.TopicEvent;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.port.out.TopicSeedPolicyPort;

import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

@Component
@ProcessingGroup("theme-projection")
public class TopicSeedPolicyProjection {
    private final TopicSeedPolicyPort policy;

    public TopicSeedPolicyProjection(TopicSeedPolicyPort policy) {
        this.policy = policy;
    }

    /** Un passage en brouillon (auteur, seuil, fermeture) est une décision éditoriale. */
    @EventHandler
    public void on(TopicEvent.TopicStatusChangedEvent event) {
        if (event.status() == TopicStatus.DRAFT) {
            policy.lock(event.topicId());
        }
    }

    @EventHandler
    public void on(QuestionEvent.QuestionDeletedEvent event) {
        policy.lock(event.topicId());
    }

    @EventHandler
    public void on(QuestionEvent.QuestionStatusChangedEvent event) {
        if (event.status() == QuestionStatus.ARCHIVED || event.status() == QuestionStatus.SUSPENDED) {
            policy.lock(event.topicId());
        }
    }
}
