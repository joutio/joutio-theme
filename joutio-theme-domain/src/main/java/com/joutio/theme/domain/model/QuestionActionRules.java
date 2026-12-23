package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.PlayerIdentifier;

import java.util.EnumSet;
import java.util.Set;

/**
 * Les actions qu'accepte {@code QuestionAggregate} d'un demandeur sur une question : ses droits
 * ({@link TopicPermissions#canEdit}, {@link TopicPermissions#canManage}) et les transitions permises depuis le statut.
 * Servies à l'atelier, elles n'affichent que des commandes acceptées ; les plafonds (retour en attente, restauration)
 * restent jugés à la commande.
 */
public final class QuestionActionRules {

    private QuestionActionRules() {
    }

    public static Set<QuestionAction> allowed(TopicPermissions permissions,
                                         PlayerIdentifier requesterId,
                                         PlayerIdentifier authorId,
                                         QuestionStatus status,
                                         boolean frozen) {
        Set<QuestionAction> actions = EnumSet.noneOf(QuestionAction.class);
        if (permissions.canEdit(requesterId, authorId, status)) {
            if (!frozen) {
                actions.add(QuestionAction.EDIT);
            }
            if (status == QuestionStatus.REJECTED) {
                actions.add(QuestionAction.RESUBMIT);
            }
            if (status != QuestionStatus.ARCHIVED) {
                actions.add(QuestionAction.ARCHIVE);
            }
            actions.add(QuestionAction.DELETE);
        }
        if (permissions.canManage()) {
            if (status != QuestionStatus.ARCHIVED && status != QuestionStatus.APPROVED) {
                actions.add(QuestionAction.APPROVE);
            }
            if (status != QuestionStatus.REJECTED) {
                actions.add(QuestionAction.REJECT);
            }
            if (status == QuestionStatus.SUSPENDED) {
                actions.add(QuestionAction.REINSTATE);
            }
            if (status == QuestionStatus.ARCHIVED) {
                actions.add(QuestionAction.RESTORE);
            }
        }
        return actions;
    }
}
