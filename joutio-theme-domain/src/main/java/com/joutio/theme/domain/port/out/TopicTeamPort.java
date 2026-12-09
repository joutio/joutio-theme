package com.joutio.theme.domain.port.out;

import com.joutio.microservice.core.domain.port.AggregatePort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.jmolecules.architecture.hexagonal.SecondaryPort;
import org.jspecify.annotations.Nullable;

/**
 * Le rôle d'un joueur dans l'équipe d'un sujet, lu dans le read model du sujet : les handlers de {@code QuestionAggregate}
 * et de {@code QuestionReportThreadAggregate} en tirent les droits du demandeur.
 */
@SecondaryPort
@AggregatePort
public interface TopicTeamPort {

    /** Aucun s'il n'est pas membre ou si le sujet n'existe plus. */
    @Nullable TopicTeamRole roleOf(TopicIdentifier topicId, PlayerIdentifier playerId);
}
