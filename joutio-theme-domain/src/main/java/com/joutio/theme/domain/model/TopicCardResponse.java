package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * La carte publique d'un sujet ({@link com.joutio.theme.domain.query.TopicQuery.GetTopicCardQuery} et pages du
 * catalogue) : ce que le catalogue et la fiche affichent. Le suivi du lecteur n'y est pas : le client le compose depuis
 * la ressource {@code followed-topics}, et les noms et visuels depuis la ressource {@code topic}.
 *
 * @param description    description française (contrat initial), voir {@code descriptions}
 * @param questionsCount questions approuvées
 * @param titles         titres personnalisés par langue puis palier, vide si aucun
 */
public record TopicCardResponse(
        String topicId,
        Map<Language, String> names,
        @Nullable String description,
        Map<Language, String> descriptions,
        @Nullable TopicCategory category,
        @Nullable String imageUrl,
        @Nullable String bannerUrl,
        @Nullable String pictogramUrl,
        int followersCount,
        int questionsCount,
        TopicStatus status,
        boolean official,
        @Nullable String creatorId,
        Map<Language, Map<String, String>> titles
) {

    public static TopicCardResponse of(Topic topic) {
        return new TopicCardResponse(
                topic.topicId(),
                topic.names() == null ? Map.of() : topic.names(),
                topic.description(),
                topic.descriptions() == null ? Map.of() : topic.descriptions(),
                topic.category(),
                topic.imageUrl(),
                topic.bannerUrl(),
                topic.pictogramUrl(),
                topic.followersCounter() == null ? 0 : topic.followersCounter(),
                topic.questionsCounter() == null ? 0 : topic.questionsCounter().getOrDefault(QuestionStatus.APPROVED, 0),
                topic.status(),
                topic.official(),
                topic.creatorId(),
                topic.titles() == null ? Map.of() : topic.titles());
    }

    public static List<TopicCardResponse> of(List<Topic> topics) {
        return topics.stream().map(TopicCardResponse::of).toList();
    }
}
