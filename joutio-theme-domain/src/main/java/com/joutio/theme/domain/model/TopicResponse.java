package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Un sujet en ressource ({@link com.joutio.theme.domain.query.TopicQuery.GetTopicQuery}) : l'état de son agrégat,
 * émis en entier par la projection à chaque changement. Les compteurs (abonnés, questions, parties) sont dans
 * {@link TopicStatsResponse}, l'équipe dans {@link TopicTeamResponse}.
 *
 * @param descriptions  description par langue
 * @param pictogramUrl  pictogramme carré, {@code null} : repli sur la vignette, puis l'univers
 * @param titles        titres personnalisés par langue puis palier, vide sans titre
 * @param closed        fermé par la modération : la publication est refusée jusqu'à la réouverture
 * @param closedReason  motif de la fermeture, communiqué à l'équipe (DSA art. 17)
 * @param version       séquence du dernier événement de {@code TopicAggregate} appliqué
 */
public record TopicResponse(
        String topicId,
        Map<Language, String> names,
        Map<Language, String> descriptions,
        TopicCategory category,
        @Nullable String imageUrl,
        @Nullable String bannerUrl,
        @Nullable String pictogramUrl,
        Map<Language, Map<String, String>> titles,
        TopicStatus status,
        boolean official,
        boolean closed,
        @Nullable String closedReason,
        String creatorId,
        long version
) {

    public static TopicResponse of(Topic topic) {
        return new TopicResponse(
                topic.topicId(),
                topic.names() == null ? Map.of() : Map.copyOf(topic.names()),
                topic.descriptions() == null ? Map.of() : Map.copyOf(topic.descriptions()),
                topic.category(),
                topic.imageUrl(),
                topic.bannerUrl(),
                topic.pictogramUrl(),
                topic.titles() == null ? Map.of() : Map.copyOf(topic.titles()),
                topic.status(),
                topic.official(),
                topic.closed(),
                topic.closedReason(),
                topic.creatorId(),
                topic.version());
    }
}
