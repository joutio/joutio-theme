package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.TopicStatus;
import org.jmolecules.architecture.cqrs.QueryModel;

import java.util.Map;

/** Un sujet dans les filtres et le formulaire de création de la console. */
@QueryModel
public record StaffTopicOption(
        TopicIdentifier topicId,
        Map<Language, String> names,
        TopicStatus status,
        int approvedQuestions,
        boolean official,
        boolean closed) {

    public static StaffTopicOption of(Topic topic, TopicPopularity popularity) {
        return new StaffTopicOption(
                topic.topicId(),
                topic.names(),
                topic.status(),
                popularity.approvedQuestions(),
                topic.official(),
                topic.closed());
    }
}
