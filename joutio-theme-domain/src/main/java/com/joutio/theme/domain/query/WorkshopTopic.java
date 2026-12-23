package com.joutio.theme.domain.query;

import com.joutio.theme.domain.model.PlayableQuestions;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicAction;
import com.joutio.theme.domain.model.TopicActionRules;
import com.joutio.theme.domain.model.TopicPermissions;
import com.joutio.theme.domain.model.TopicQuota;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/**
 * Un sujet de l'atelier vu par un lecteur : son rôle, ce qu'il peut en faire ({@link TopicActionRules}), le gel, les
 * questions jouables (publication) et comptées (plafond), et ce qui attend sa modération, à zéro s'il ne modère pas.
 * Calculé à la lecture depuis les read models et les règles du domaine ; jamais stocké.
 */
@QueryModel
public record WorkshopTopic(Topic topic,
                            @Nullable TopicTeamRole role,
                            Set<TopicAction> actions,
                            boolean frozen,
                            int playableQuestions,
                            long countedQuestions,
                            int maxQuestions,
                            TopicModeration moderation) {

    public WorkshopTopic {
        actions = Set.copyOf(actions);
    }

    public static WorkshopTopic of(Topic topic,
                                   RequesterRights viewer,
                                   TopicQuota quota,
                                   PlayableQuestions playable,
                                   TopicModeration moderation) {
        TopicTeamRole role = topic.team().roleOf(viewer.playerId());
        TopicPermissions permissions = viewer.permissions(role);
        Set<TopicAction> actions = TopicActionRules.allowed(viewer, permissions, topic.team(), topic.status(), topic.closed(),
                quota);
        TopicModeration visible = moderation;
        if (!actions.contains(TopicAction.MODERATE)) {
            visible = TopicModeration.empty(topic.topicId());
        }
        return new WorkshopTopic(topic, role, actions, quota.frozen(), playable.count(), quota.countedQuestions(),
                quota.maxQuestions(), visible);
    }

    /** Ce qui attend le lecteur : questions à valider et questions signalées ; zéro s'il ne modère pas. */
    public int todo() {
        return moderation.pendingQuestions() + moderation.reportedQuestions();
    }
}
