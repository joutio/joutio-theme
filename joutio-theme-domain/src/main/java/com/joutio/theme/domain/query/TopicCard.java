package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicStatus;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * La carte publique d'un sujet, dans le catalogue et les recommandations : le sujet et sa popularité. Le suivi du
 * lecteur n'y est pas : le client le compose depuis ses sujets suivis (player).
 *
 * @param approvedQuestions questions approuvées
 * @param titles            titres personnalisés par langue puis palier, vide sans titre
 */
@QueryModel
public record TopicCard(
        TopicIdentifier topicId,
        Map<Language, String> names,
        Map<Language, String> descriptions,
        TopicCategory category,
        @Nullable String imageUrl,
        @Nullable String bannerUrl,
        @Nullable String pictogramUrl,
        int followers,
        int games,
        int approvedQuestions,
        TopicStatus status,
        boolean official,
        PlayerIdentifier creatorId,
        Map<Language, Map<String, String>> titles
) {

    public static TopicCard of(Topic topic, TopicPopularity popularity) {
        return new TopicCard(
                topic.topicId(),
                topic.names(),
                topic.descriptions(),
                topic.category(),
                topic.imageUrl(),
                topic.bannerUrl(),
                topic.pictogramUrl(),
                popularity.followers(),
                popularity.games(),
                popularity.approvedQuestions(),
                topic.status(),
                topic.official(),
                topic.creatorId(),
                topic.titles());
    }
}
