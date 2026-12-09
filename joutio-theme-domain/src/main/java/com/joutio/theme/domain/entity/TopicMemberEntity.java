package com.joutio.theme.domain.entity;

import com.joutio.theme.domain.aggregate.TopicAggregate;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.jmolecules.ddd.types.Entity;

/** Un membre de l'équipe d'un sujet et son rôle ; le créateur en est le premier, protégé. */
public class TopicMemberEntity implements Entity<TopicAggregate, PlayerIdentifier> {

    private final PlayerIdentifier id;
    private TopicTeamRole role;

    public TopicMemberEntity(PlayerIdentifier id, TopicTeamRole role) {
        this.id = id;
        this.role = role;
    }

    @Override
    public PlayerIdentifier getId() {
        return id;
    }

    public TopicTeamRole role() {
        return role;
    }

    public boolean has(TopicTeamRole role) {
        return this.role == role;
    }

    public void updateRole(TopicTeamRole role) {
        this.role = role;
    }

    /** Une entité se reconnaît à son identité. */
    @Override
    public boolean equals(Object other) {
        return other instanceof TopicMemberEntity entity && id.equals(entity.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
