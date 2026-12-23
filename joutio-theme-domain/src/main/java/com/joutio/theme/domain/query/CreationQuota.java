package com.joutio.theme.domain.query;

import com.joutio.theme.domain.model.CreatorQuota;
import com.joutio.theme.domain.model.PlayerPlan;
import org.jmolecules.architecture.cqrs.QueryModel;

/**
 * Les plafonds de création d'un joueur et où il en est : son plan, ses sujets publiés, le gel de ses sujets publiés
 * ({@link CreatorQuota#frozen}). Calculé à la lecture ; jamais stocké.
 *
 * @param premiumMaxPublishedTopics le plafond de sujets publiés de Premium, que l'offre Premium chiffre
 */
@QueryModel
public record CreationQuota(PlayerPlan plan,
                            long publishedTopics,
                            int maxPublishedTopics,
                            int premiumMaxPublishedTopics,
                            int maxQuestionsPerTopic,
                            boolean frozen) {

    public static CreationQuota of(CreatorQuota creator) {
        return new CreationQuota(
                creator.plan(),
                creator.publishedTopics(),
                creator.plan().maxPublishedTopics(),
                PlayerPlan.PREMIUM.maxPublishedTopics(),
                creator.plan().maxQuestionsPerTopic(),
                creator.frozen());
    }
}
