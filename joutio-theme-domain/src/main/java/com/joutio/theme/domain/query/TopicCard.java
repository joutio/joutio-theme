package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescriptions;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicStatus;
import com.joutio.theme.domain.model.TopicTitles;
import org.jmolecules.architecture.cqrs.QueryModel;
import org.jspecify.annotations.Nullable;

/**
 * La carte publique d'un sujet, dans le catalogue et les recommandations : le sujet et sa popularité. Le suivi du
 * lecteur n'y est pas : le client le compose depuis ses sujets suivis (player).
 *
 * @param approvedQuestions questions approuvées
 */
@QueryModel
public record TopicCard(
        TopicIdentifier topicId,
        TopicNames names,
        TopicDescriptions descriptions,
        TopicCategory category,
        @Nullable MediaUrl imageUrl,
        @Nullable MediaUrl bannerUrl,
        @Nullable MediaUrl pictogramUrl,
        int followers,
        int games,
        int approvedQuestions,
        TopicStatus status,
        boolean official,
        PlayerIdentifier creatorId,
        TopicTitles titles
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
