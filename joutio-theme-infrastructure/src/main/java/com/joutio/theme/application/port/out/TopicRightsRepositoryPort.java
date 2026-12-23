package com.joutio.theme.application.port.out;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.TopicTeamRole;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** L'écriture des tables {@code cmd_*} des droits : plan et rôle d'administrateur des joueurs, équipes des sujets. */
@SecondaryPort
public interface TopicRightsRepositoryPort {

    void savePlan(PlayerIdentifier playerId, PlayerPlan plan);

    void saveStaff(PlayerIdentifier playerId, boolean staff);

    void saveMember(TopicIdentifier topicId, PlayerIdentifier playerId, TopicTeamRole role);

    void deleteMember(TopicIdentifier topicId, PlayerIdentifier playerId);

    void deleteTeam(TopicIdentifier topicId);

    /**
     * Compte supprimé : ses droits, ses places dans les équipes, et les équipes de ses sujets, effacés sans événement de
     * l'event store.
     */
    void forget(PlayerIdentifier playerId);
}
