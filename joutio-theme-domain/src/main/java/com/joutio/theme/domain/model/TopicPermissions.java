package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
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

    public static TopicPermissions forMember(@Nullable TopicTeamRole role, PlayerPlan plan) {
        boolean owner = role == TopicTeamRole.CREATOR;
        boolean premiumAdmin = role == TopicTeamRole.ADMIN && plan.premium();
        boolean manager = owner || premiumAdmin;
        return new TopicPermissions(role, role != null, manager, manager, manager && plan.premium());
    }

    /**
     * Modifier, archiver, renvoyer ou supprimer une question : un gestionnaire, toute question ; un membre, les siennes
     * tant qu'elles sont en attente ou rejetées.
     */
    public boolean canEdit(PlayerIdentifier requesterId, PlayerIdentifier authorId, QuestionStatus status) {
        if (canManage) {
            return true;
        }
        boolean editable = status == QuestionStatus.PENDING || status == QuestionStatus.REJECTED;
        return canContribute && requesterId.equals(authorId) && editable;
    }
}
