package com.joutio.theme.application.port.out;

import com.joutio.microservice.core.application.port.AggregatePort;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.model.RequesterRights;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Les droits d'un joueur, lus dans la mini-projection côté commande ({@code cmd_player_rights}, groupe
 * {@code theme-command-rights}) : son plan et son rôle d'administrateur, deux faits d'identity. Le domaine en tire les
 * droits sur un sujet ({@link RequesterRights#permissions}).
 */
@SecondaryPort
@AggregatePort
public interface RequesterRightsPort {

    /** {@code FREE} et sans rôle d'administrateur sans fait recopié. */
    RequesterRights rightsOf(PlayerIdentifier playerId);
}
