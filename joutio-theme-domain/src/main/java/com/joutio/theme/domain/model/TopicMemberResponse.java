package com.joutio.theme.domain.model;

/** Un membre de l'équipe d'un sujet : son id et son rôle enregistré (le Premium, chez identity, n'y est pas). */
public record TopicMemberResponse(String userId, TopicTeamRole role) {
}
