package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

/**
 * Les droits de celui qui envoie une commande, lus côté commande ({@code RequesterRightsPort}) : son plan et son rôle
 * d'administrateur, deux faits d'identity. La commande ne porte que son identifiant.
 *
 * @param staff administrateur de Joutio (console, modération) : tous les droits sur les sujets et les questions
 */
public record RequesterRights(PlayerIdentifier playerId, PlayerPlan plan, boolean staff) implements ValueObject {

    /**
     * Le compte système (seed, politiques, suppression de compte) a tous les droits, sans attendre la copie de son fait
     * staff.
     */
    public static RequesterRights of(PlayerIdentifier playerId, PlayerPlan plan, boolean staff) {
        return new RequesterRights(playerId, plan, staff || playerId.designatesSystem());
    }

    /** Droits du demandeur, membre de l'équipe avec ce rôle ({@code null} s'il n'en est pas). */
    public TopicPermissions permissions(@Nullable TopicTeamRole role) {
        if (staff) {
            return new TopicPermissions(role, true, true, true, true);
        }
        return TopicPermissions.forMember(role, plan);
    }
}
