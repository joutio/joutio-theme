package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.constant.JoutioConstants;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

/**
 * Qui envoie une commande, avec ce que les règles de l'équipe demandent de lui. Le Premium, tenu par identity, est
 * préparé par l'appelant (le BFF) ; le rôle dans l'équipe est lu par l'agrégat du sujet, ou préparé par le handler
 * applicatif pour une question ou un signalement ({@link TopicPermissions}).
 *
 * @param premium un droit Premium est actif
 * @param staff   administrateur de Joutio (console, modération) : tous les droits sur les sujets et les questions
 */
public record Requester(PlayerIdentifier playerId, boolean premium, boolean staff) implements ValueObject {

    /** Un joueur. */
    public static Requester player(PlayerIdentifier playerId, boolean premium) {
        return new Requester(playerId, premium, false);
    }

    /** Un administrateur de Joutio. */
    public static Requester staff(PlayerIdentifier playerId) {
        return new Requester(playerId, true, true);
    }

    /** Le système (seed, politiques, suppression de compte) : tous les droits. */
    public static Requester system() {
        return new Requester(new PlayerIdentifier(JoutioConstants.SYSTEM_USER_ID), true, true);
    }

    /** Droits du demandeur, membre de l'équipe avec ce rôle ({@code null} s'il n'en est pas). */
    public TopicPermissions permissions(@Nullable TopicTeamRole role) {
        if (staff) {
            return new TopicPermissions(role, true, true, true, true);
        }
        return TopicPermissions.forMember(role, premium);
    }
}
