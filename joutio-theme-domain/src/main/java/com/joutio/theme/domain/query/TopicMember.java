package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.jmolecules.architecture.cqrs.QueryModel;

/** Un membre de l'équipe d'un sujet et son rôle. */
@QueryModel
public record TopicMember(PlayerIdentifier memberId, TopicTeamRole role) {
}
