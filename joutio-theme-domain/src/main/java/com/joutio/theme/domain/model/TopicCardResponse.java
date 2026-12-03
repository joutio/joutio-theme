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

    public static TopicCardResponse of(Topic topic, @Nullable TopicPopularity popularity) {
        return new TopicCardResponse(
                topic.topicId(),
                topic.names(),
                topic.descriptionIn(Language.FR),
                topic.descriptions(),
                topic.category(),
                topic.imageUrl(),
                topic.bannerUrl(),
                topic.pictogramUrl(),
                popularity == null ? 0 : popularity.followers(),
                popularity == null ? 0 : popularity.approvedQuestions(),
                topic.status(),
                topic.official(),
                topic.creatorId(),
                topic.titles());
    }

    public static List<TopicCardResponse> of(TopicPage page) {
        return page.topics().stream().map(topic -> of(topic, page.popularities().get(topic.topicId()))).toList();
    }
}
