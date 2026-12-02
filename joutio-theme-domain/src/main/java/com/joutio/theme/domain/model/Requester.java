package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.constant.JoutioConstants;

/**
 * Qui envoie une commande, avec ce que les règles de l'équipe demandent de lui. Le Premium, tenu par identity, est
 * préparé par l'appelant (le BFF) ; les agrégats en déduisent les droits ({@link TopicPermissions}).
 *
 * @param premium un droit Premium est actif
 * @param staff   administrateur de Joutio (console, modération) : tous les droits sur les sujets et les questions
 */
public record Requester(String userId, boolean premium, boolean staff) {

    /** Un joueur. */
    public static Requester player(String userId, boolean premium) {
        return new Requester(userId, premium, false);
    }

    /** Un administrateur de Joutio. */
    public static Requester staff(String userId) {
        return new Requester(userId, true, true);
    }

    /** Le système (seed, politiques, suppression de compte) : tous les droits. */
    public static Requester system() {
        return new Requester(JoutioConstants.SYSTEM_USER_ID, true, true);
    }

    /** Droits du demandeur, membre de l'équipe avec ce rôle ({@code null} s'il n'en est pas). */
    public TopicPermissions permissions(TopicTeamRole role) {
        return staff
                ? new TopicPermissions(role, true, true, true, true)
                : TopicPermissions.forMember(role, premium);
    }
}
