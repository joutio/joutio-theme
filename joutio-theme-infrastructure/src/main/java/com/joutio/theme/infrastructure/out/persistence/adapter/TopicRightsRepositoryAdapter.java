package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.application.port.out.TopicRightsRepositoryPort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandPlayerRightsJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandTopicMemberJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.CommandTopicMemberKey;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandPlayerRightsJpaRepository;
import com.joutio.theme.infrastructure.out.persistence.repository.CommandTopicMemberJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** L'écriture des tables {@code cmd_*} des droits, chaque ligne par son identifiant. */
@Component
@SecondaryAdapter
public class TopicRightsRepositoryAdapter implements TopicRightsRepositoryPort {

    private final CommandPlayerRightsJpaRepository plans;
    private final CommandTopicMemberJpaRepository members;

    public TopicRightsRepositoryAdapter(CommandPlayerRightsJpaRepository plans, CommandTopicMemberJpaRepository members) {
        this.plans = plans;
        this.members = members;
    }

    @Override
    @Transactional
    public void savePlan(PlayerIdentifier playerId, PlayerPlan plan) {
        CommandPlayerRightsJpaEntity entity = rightsOf(playerId);
        entity.setPlan(plan.name());
        plans.save(entity);
    }

    @Override
    @Transactional
    public void saveStaff(PlayerIdentifier playerId, boolean staff) {
        CommandPlayerRightsJpaEntity entity = rightsOf(playerId);
        entity.setStaff(staff);
        plans.save(entity);
    }

    @Override
    @Transactional
    public void saveMember(TopicIdentifier topicId, PlayerIdentifier playerId, TopicTeamRole role) {
        CommandTopicMemberJpaEntity entity = new CommandTopicMemberJpaEntity();
        entity.setId(new CommandTopicMemberKey(topicId.value(), playerId.value()));
        entity.setRole(role.name());
        members.save(entity);
    }

    @Override
    @Transactional
    public void deleteMember(TopicIdentifier topicId, PlayerIdentifier playerId) {
        members.deleteById(new CommandTopicMemberKey(topicId.value(), playerId.value()));
    }

    @Override
    @Transactional
    public void deleteTeam(TopicIdentifier topicId) {
        members.deleteByIdTopicIdIn(List.of(topicId.value()));
    }

    @Override
    @Transactional
    public void forget(PlayerIdentifier playerId) {
        List<String> ownedTopicIds = members.findByIdPlayerIdAndRole(playerId.value(), TopicTeamRole.CREATOR.name())
                .stream()
                .map(member -> member.getId().topicId())
                .toList();
        members.deleteByIdTopicIdIn(ownedTopicIds);
        members.deleteByIdPlayerId(playerId.value());
        plans.deleteById(playerId.value());
    }

    /** La ligne du joueur, ou une ligne {@code FREE} sans rôle d'administrateur : chaque fait n'en change qu'une part. */
    private CommandPlayerRightsJpaEntity rightsOf(PlayerIdentifier playerId) {
        return plans.findById(playerId.value()).orElseGet(() -> {
            CommandPlayerRightsJpaEntity created = new CommandPlayerRightsJpaEntity();
            created.setPlayerId(playerId.value());
            created.setPlan(PlayerPlan.FREE.name());
            return created;
        });
    }
}
