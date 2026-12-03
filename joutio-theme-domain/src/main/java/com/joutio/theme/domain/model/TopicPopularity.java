package com.joutio.theme.domain.model;

import com.joutio.theme.domain.event.TopicPopularityEvent;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

/**
 * La popularité d'un sujet ({@code TopicPopularityAggregate}) : ce que la fiche et les cartes affichent, et ce qui
 * trie le catalogue.
 *
 * @param followers         joueurs qui suivent le sujet
 * @param games             parties créées sur le sujet, bots compris
 * @param approvedQuestions questions approuvées
 * @param freshAt           dernière publication ou dernier changement du nombre de questions approuvées : le tri
 *                          « Fraîchement mis à jour », {@code null} tant que rien n'est arrivé
 * @param version           séquence du dernier événement appliqué
 */
public record TopicPopularity(String topicId, int followers, int games, int approvedQuestions,
                              @Nullable Instant freshAt, long version) {

    /** La popularité après {@code event}, de séquence {@code version}. */
    public static TopicPopularity of(TopicPopularityEvent event, long version) {
        return switch (event) {
            case TopicPopularityEvent.TopicPopularityChangedEvent changed -> new TopicPopularity(changed.topicId(),
                    changed.followers(), changed.games(), changed.approvedQuestions(), changed.freshAt(), version);
        };
    }
}
