package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.constant.JoutioConstants;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import org.jmolecules.ddd.types.ValueObject;

/**
 * Ce que le créateur d'un sujet occupe dans son plan : son plan et ses sujets publiés, recopiés côté commande. Un
 * comptage peut avoir le léger retard de sa projection. Le compte système n'est pas plafonné.
 *
 * @param publishedTopics ses sujets publiés, le sujet jugé compris s'il l'est
 */
public record CreatorQuota(PlayerIdentifier creatorId, PlayerPlan plan, long publishedTopics) implements ValueObject {

    public boolean exempt() {
        return JoutioConstants.SYSTEM_USER_ID.equals(creatorId.value());
    }

    /**
     * Gel : un créateur sans Premium au-delà du plafond gratuit ne modifie plus ses sujets publiés ni leurs questions,
     * jusqu'à dépublier ou repasser Premium. Rien n'est dépublié d'office.
     */
    public boolean frozen() {
        return !exempt()
                && plan == PlayerPlan.FREE
                && publishedTopics > PlayerPlan.FREE.maxPublishedTopics();
    }
}
