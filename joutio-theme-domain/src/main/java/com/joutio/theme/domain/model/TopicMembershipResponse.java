package com.joutio.theme.domain.model;

/** Un sujet dont le joueur est membre, et son rôle dans l'équipe. */
public record TopicMembershipResponse(String topicId, TopicTeamRole role) {
}
