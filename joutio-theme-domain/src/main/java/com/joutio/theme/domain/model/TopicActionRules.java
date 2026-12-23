package com.joutio.theme.domain.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Les actions qu'accepte {@code TopicAggregate} (et la création d'une question) d'un lecteur sur un sujet : ses droits,
 * le statut du sujet, sa fermeture et son gel. Les conditions que seule la commande peut juger (questions jouables,
 * plafonds, Premium du membre ajouté) restent à la commande.
 */
public final class TopicActionRules {

    private TopicActionRules() {
    }

    public static Set<TopicAction> allowed(RequesterRights viewer,
                                      TopicPermissions permissions,
                                      TopicTeam team,
                                      TopicStatus status,
                                      boolean closed,
                                      TopicQuota quota) {
        boolean frozen = quota.frozen() && !viewer.staff();
        Set<TopicAction> actions = EnumSet.noneOf(TopicAction.class);
        if (permissions.canManage()) {
            actions.add(TopicAction.MODERATE);
            if (!frozen) {
                actions.add(TopicAction.EDIT);
            }
            if (status == TopicStatus.DRAFT && !closed) {
                actions.add(TopicAction.PUBLISH);
            }
            if (status == TopicStatus.PUBLISHED) {
                actions.add(TopicAction.UNPUBLISH);
            }
        }
        if (status == TopicStatus.DRAFT && (viewer.staff() || team.isCreator(viewer.playerId()))) {
            actions.add(TopicAction.DELETE);
        }
        if (permissions.canContribute() && !frozen) {
            actions.add(TopicAction.ADD_QUESTION);
        }
        if (permissions.canManageTeam()) {
            actions.add(TopicAction.MANAGE_TEAM);
        }
        if (permissions.canAddMembers()) {
            actions.add(TopicAction.ADD_MEMBERS);
        }
        return actions;
    }
}
