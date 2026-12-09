package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** L'équipe d'un sujet : le rôle de chaque membre ; un seul créateur, toujours membre, dont le rôle ne change pas. */
public record TopicTeam(Map<PlayerIdentifier, TopicTeamRole> members) implements ValueObject {

    public TopicTeam {
        long creators = members.values().stream().filter(role -> role == TopicTeamRole.CREATOR).count();
        if (creators != 1) {
            throw new IllegalArgumentException("A topic team has exactly one creator");
        }
        members = Map.copyOf(members);
    }

    /** L'équipe d'un sujet créé : son créateur seul. */
    public static TopicTeam createdBy(PlayerIdentifier creatorId) {
        return new TopicTeam(Map.of(creatorId, TopicTeamRole.CREATOR));
    }

    /** Le rôle du joueur, {@code null} s'il n'est pas de l'équipe. */
    public @Nullable TopicTeamRole roleOf(PlayerIdentifier playerId) {
        return members.get(playerId);
    }

    public PlayerIdentifier creator() {
        for (Map.Entry<PlayerIdentifier, TopicTeamRole> member : members.entrySet()) {
            if (member.getValue() == TopicTeamRole.CREATOR) {
                return member.getKey();
            }
        }
        throw new IllegalStateException("A topic team has exactly one creator");
    }

    public boolean includes(PlayerIdentifier playerId) {
        return members.containsKey(playerId);
    }

    public boolean isCreator(PlayerIdentifier playerId) {
        return members.get(playerId) == TopicTeamRole.CREATOR;
    }

    /** Un rôle se donne à tout joueur sauf au créateur, et jamais le rôle de créateur. */
    public boolean assignable(PlayerIdentifier playerId, TopicTeamRole role) {
        return role != TopicTeamRole.CREATOR && !isCreator(playerId);
    }

    public TopicTeam with(PlayerIdentifier playerId, TopicTeamRole role) {
        Map<PlayerIdentifier, TopicTeamRole> next = new HashMap<>(members);
        next.put(playerId, role);
        return new TopicTeam(next);
    }

    public TopicTeam without(PlayerIdentifier playerId) {
        Map<PlayerIdentifier, TopicTeamRole> next = new HashMap<>(members);
        next.remove(playerId);
        return new TopicTeam(next);
    }
}
