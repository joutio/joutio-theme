package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;

import org.jspecify.annotations.Nullable;

import java.util.Map;

/**
 * Un sujet dans les filtres et le formulaire de création de la console : noms, statut, questions approuvées, badge
 * officiel, fermeture par la modération.
 */
public record AdminTopicOptionResponse(
        String topicId,
        Map<Language, String> names,
        TopicStatus status,
        int approvedQuestions,
        boolean official,
        boolean closed
) {

    public static AdminTopicOptionResponse of(Topic topic, @Nullable TopicPopularity popularity) {
        int approved = popularity == null ? 0 : popularity.approvedQuestions();
        return new AdminTopicOptionResponse(topic.topicId(), topic.names(), topic.status(), approved, topic.official(),
                topic.closed());
    }
}
