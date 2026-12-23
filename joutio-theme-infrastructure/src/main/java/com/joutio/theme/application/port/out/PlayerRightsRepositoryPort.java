package com.joutio.theme.application.port.out;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.model.PlayerPlan;
import com.joutio.theme.domain.model.RequesterRights;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Le read model des droits des joueurs, lu par les requêtes qui jugent des droits du lecteur. */
@SecondaryPort
public interface PlayerRightsRepositoryPort {

    void savePlan(PlayerIdentifier playerId, PlayerPlan plan);

    void saveStaff(PlayerIdentifier playerId, boolean staff);

    /** {@code FREE} et sans rôle d'administrateur sans fait recopié. */
    RequesterRights rightsOf(PlayerIdentifier playerId);

    void delete(PlayerIdentifier playerId);
}
