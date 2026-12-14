package com.joutio.theme.domain.model;

import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

/**
 * Droits effectifs d'un membre de l'équipe : un administrateur enregistré sans Premium agit comme un rédacteur.
 *
 * @param canContribute rédiger des questions (tout membre)
 * @param canManage     gérer le sujet et modérer ses questions (créateur, administrateur Premium)
 * @param canManageTeam retirer des membres, changer leur rôle
 * @param canAddMembers ajouter un membre (gestionnaire Premium)
 */
public record TopicPermissions(
        @Nullable TopicTeamRole role,
        boolean canContribute,
        boolean canManage,
        boolean canManageTeam,
        boolean canAddMembers
) implements ValueObject {

    public static TopicPermissions forMember(@Nullable TopicTeamRole role, boolean premium) {
        boolean owner = role == TopicTeamRole.CREATOR;
        boolean premiumAdmin = role == TopicTeamRole.ADMIN && premium;
        boolean manager = owner || premiumAdmin;
        return new TopicPermissions(role, role != null, manager, manager, manager && premium);
    }
}
