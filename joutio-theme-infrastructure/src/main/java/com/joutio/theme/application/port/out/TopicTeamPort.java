package com.joutio.theme.application.port.out;

import com.joutio.microservice.core.application.port.AggregatePort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.jmolecules.architecture.hexagonal.SecondaryPort;
import org.jspecify.annotations.Nullable;

/**
 * Le rôle d'un joueur dans l'équipe d'un sujet, pour un agrégat qui n'est pas le sujet (question, fil de
 * signalements), lu dans la mini-projection côté commande ({@code cmd_topic_member}, groupe
 * {@code theme-command-rights}).
 */
@SecondaryPort
@AggregatePort
public interface TopicTeamPort {

    /** Aucun s'il n'est pas membre ou si le sujet n'existe plus. */
    @Nullable TopicTeamRole roleOf(TopicIdentifier topicId, PlayerIdentifier playerId);
}
