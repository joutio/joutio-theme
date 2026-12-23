package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.application.port.out.RequesterRightsPort;
import com.joutio.theme.application.port.out.TopicTeamPort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.RequesterRights;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandTopicMemberKey;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandPlayerRightsJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandTopicMemberJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** La lecture des tables {@code cmd_*} des droits : droits d'un joueur, rôle dans l'équipe d'un sujet. */
@Component
@SecondaryAdapter
public class CommandRightsAdapter implements RequesterRightsPort, TopicTeamPort {

    private final CommandPlayerRightsJpaRepository plans;
    private final CommandTopicMemberJpaRepository members;

    public CommandRightsAdapter(CommandPlayerRightsJpaRepository plans, CommandTopicMemberJpaRepository members) {
        this.plans = plans;
        this.members = members;
    }

    @Override
    @Transactional(readOnly = true)
    public RequesterRights rightsOf(PlayerIdentifier playerId) {
        return plans.findById(playerId.value())
                .map(entity -> RequesterRights.of(playerId, PlayerPlan.valueOf(entity.getPlan()), entity.isStaff()))
                .orElseGet(() -> RequesterRights.of(playerId, PlayerPlan.FREE, false));
    }

    @Override
    @Transactional(readOnly = true)
    public @Nullable TopicTeamRole roleOf(TopicIdentifier topicId, PlayerIdentifier playerId) {
        return members.findById(new CommandTopicMemberKey(topicId.value(), playerId.value()))
                .map(entity -> TopicTeamRole.valueOf(entity.getRole()))
                .orElse(null);
    }
}
