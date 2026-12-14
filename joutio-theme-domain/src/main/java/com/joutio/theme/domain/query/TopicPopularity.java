package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.TopicIdentifier;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * La popularité d'un sujet, read model sans agrégat tenu par {@code TopicPopularityProjection} : ce que la fiche et
 * les cartes affichent, et ce qui trie le catalogue.
 *
 * @param followers         joueurs qui suivent le sujet (faits de player)
 * @param games             parties créées sur le sujet, bots compris
 * @param approvedQuestions questions approuvées
 * @param freshAt           dernière publication ou dernier changement du nombre de questions approuvées, {@code null}
 *                          tant que rien n'est arrivé
 * @param version           version de la ligne, -1 avant le premier fait compté
 */
@QueryModel
public record TopicPopularity(TopicIdentifier topicId,
                              int followers,
                              int games,
                              int approvedQuestions,
                              @Nullable Instant freshAt,
                              long version) {

    /** Un sujet dont rien n'est encore compté. */
    public static TopicPopularity empty(TopicIdentifier topicId) {
        return new TopicPopularity(topicId, 0, 0, 0, null, -1);
    }
}
